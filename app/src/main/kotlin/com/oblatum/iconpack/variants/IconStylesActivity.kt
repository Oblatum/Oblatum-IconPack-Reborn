package com.oblatum.iconpack.variants

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Intent
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.AppCompatImageView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.toColorInt
import androidx.core.net.toUri
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.color.MaterialColors
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.radiobutton.MaterialRadioButton
import com.google.android.material.switchmaterial.SwitchMaterial
import com.google.android.material.textview.MaterialTextView
import com.oblatum.iconpack.R
import com.oblatum.iconpack.ui.miuix.AppStyle
import com.oblatum.iconpack.ui.miuix.HyperOsStyle
import com.oblatum.iconpack.ui.miuix.LauncherRefreshUi
import com.oblatum.iconpack.ui.miuix.OblatumDialog
import com.oblatum.iconpack.ui.miuix.OblatumTheme
import com.oblatum.iconpack.ui.miuix.SystemIconsScreen
import com.oblatum.iconpack.ui.miuix.SystemIconsState
import dev.jahir.blueprint.data.models.IconSystem
import dev.jahir.blueprint.extensions.drawableRes
import dev.jahir.frames.data.Preferences
import dev.jahir.frames.extensions.resources.dpToPx
import dev.jahir.frames.ui.activities.base.BaseThemedActivity

class IconStylesActivity : BaseThemedActivity<Preferences>(),
    SharedPreferences.OnSharedPreferenceChangeListener {
    override val preferences: Preferences by lazy { Preferences(this) }
    override fun defaultTheme() = HyperOsStyle.theme(this, R.style.MyApp_Default)
    override fun amoledTheme() = HyperOsStyle.theme(this, R.style.MyApp_Default_Amoled)
    override fun defaultMaterialYouTheme() = HyperOsStyle.theme(this, R.style.MyApp_Default_MaterialYou)
    override fun amoledMaterialYouTheme() = HyperOsStyle.theme(this, R.style.MyApp_Default_Amoled_MaterialYou)

    private val prefs by lazy { IconUpdates.prefs(this) }
    private lateinit var installed: InstalledIcons
    private lateinit var selected: IconSystem
    private lateinit var hostView: View
    private var styleAtCreate: AppStyle = AppStyle.OBLATUM_PAPER
    private var state by mutableStateOf<SystemIconsState?>(null)
    private var showGuide by mutableStateOf(false)
    private var diagnostics by mutableStateOf<String?>(null)
    private var showManualRefresh by mutableStateOf(false)
    private var m3Dialog: AlertDialog? = null
    private var lastMaterialOptionsKey: String? = null
    private var launcherEntriesCache: Set<String>? = null
    private var refreshEnv: LauncherRefreshEnvironment? = null
    private var returningFromSettings = false
    private var pendingRefreshAckOnStop = 0L
    private var localRefreshAckSeq = 0L
    private var lastObservedPendingRefreshSeq = 0L
    private var launchFallbackToManual = false
    private var lastRefreshLaunchMonoMs = 0L
    private var autoApplyPending = false
    private var launchedFromRestorePrompt = false
    private var submitted = false
    private var submitInFlight = false
    private var resumed = false
    private var editing = false
    private var queued = false
    private var notice: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        styleAtCreate = HyperOsStyle.current(this)
        if (styleAtCreate.usesMiuixShell) HyperOsStyle.clearMaterialThemeOptions(this, preferences)
        super.onCreate(savedInstanceState)
        if (!IconUpdates.consent(this)) {
            finish()
            return
        }
        installed = runCatching { InstalledIcons(this) }.getOrElse {
            Toast.makeText(this, R.string.icon_read_error, Toast.LENGTH_LONG).show()
            finish()
            return
        }
        returningFromSettings = savedInstanceState?.getBoolean("settings") == true
        pendingRefreshAckOnStop = savedInstanceState?.getLong("refreshAckOnStop", 0L) ?: 0L
        localRefreshAckSeq = savedInstanceState?.getLong("localRefreshAckSeq", 0L) ?: 0L
        lastObservedPendingRefreshSeq = savedInstanceState?.getLong("lastPendingRefreshSeq", 0L) ?: 0L
        launchFallbackToManual = savedInstanceState?.getBoolean("launchFallbackToManual") == true
        showManualRefresh = savedInstanceState?.getBoolean("manualRefresh") == true
        val autoApplyKey = if (savedInstanceState == null) {
            intent?.getStringExtra(EXTRA_AUTO_APPLY_SYSTEM)
        } else null
        val normalizedAutoApply = normalizeSelectable(autoApplyKey)
        selected = normalizeSelectable(savedInstanceState?.getString("selection"))
            ?: normalizedAutoApply
            ?: wanted()
        autoApplyPending = savedInstanceState == null &&
            normalizedAutoApply != null &&
            selected.key == normalizedAutoApply.key
        launchedFromRestorePrompt = savedInstanceState?.getBoolean("fromRestore") == true || autoApplyPending
        editing = savedInstanceState?.getBoolean("editing") == true || autoApplyPending
        showGuide = savedInstanceState?.getBoolean("guide") == true
        if (savedInstanceState?.getBoolean("details") == true) diagnostics = details()

        if (styleAtCreate.usesMiuixShell) {
            enableEdgeToEdge()
            hostView = ComposeView(this).apply {
                id = R.id.oblatum_systems
                setContent {
                    OblatumTheme(appStyle = styleAtCreate, syncSystemBars = true) {
                        state?.let { screen ->
                            SystemIconsScreen(
                                state = screen,
                                onBack = ::finish,
                                onChoose = { choose(it) },
                                onRestore = { enabled ->
                                    IconUpdates.dispatch(this@IconStylesActivity) { IconUpdates.setRestore(it, enabled) }
                                },
                                onOpenLauncherRefresh = ::openLauncherRefresh,
                                onDismissLauncherRefresh = ::dismissLauncherRefresh,
                                onDetails = ::openDiagnosticsDialog,
                                onApply = ::applySelection,
                                dialogs = { Dialogs() },
                            )
                        }
                    }
                }
            }
            setContentView(hostView)
        } else {
            setContentView(R.layout.activity_icon_styles_m3)
            val view = findViewById<View>(R.id.icon_styles_m3_root)
            hostView = view
            setupMaterial3View(view)
            when {
                showGuide -> showMaterial3GuideDialog()
                diagnostics != null -> diagnostics?.let(::showMaterial3DiagnosticsDialog)
                showManualRefresh -> {
                    val steps = manualRefreshSteps(currentRefreshEnv().family)
                    if (steps.isNotBlank()) showMaterial3ManualRefreshDialog(steps)
                    else showManualRefresh = false
                }
            }
        }
    }

    private fun resolveSurfaceContainer(high: Boolean = false): Int {
        val surface = MaterialColors.getColor(this, com.google.android.material.R.attr.colorSurface, Color.WHITE)
        val onSurface = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurface, Color.BLACK)
        val attr = if (high) {
            com.google.android.material.R.attr.colorSurfaceContainerHigh
        } else {
            com.google.android.material.R.attr.colorSurfaceContainerLow
        }
        val resolved = MaterialColors.getColor(this, attr, Color.TRANSPARENT)
        if (resolved != Color.TRANSPARENT) return resolved
        val dark = ColorUtils.calculateLuminance(surface) < 0.35
        val ratio = when {
            high && dark -> 0.14f
            high -> 0.075f
            dark -> 0.08f
            else -> 0.045f
        }
        return ColorUtils.blendARGB(surface, ColorUtils.setAlphaComponent(onSurface, 255), ratio)
    }

    private fun resolveSecondaryContainer(accent: Int): Int {
        val resolved = MaterialColors.getColor(this, com.google.android.material.R.attr.colorSecondaryContainer, Color.TRANSPARENT)
        if (resolved != Color.TRANSPARENT) return resolved
        val surface = MaterialColors.getColor(this, com.google.android.material.R.attr.colorSurface, Color.WHITE)
        val dark = ColorUtils.calculateLuminance(surface) < 0.35
        return ColorUtils.blendARGB(surface, accent, if (dark) 0.24f else 0.14f)
    }

    private fun setupMaterial3View(root: View) {
        val onSurface = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurface, Color.BLACK)
        val onSurfaceVariant = MaterialColors.getColor(
            this,
            com.google.android.material.R.attr.colorOnSurfaceVariant,
            ColorUtils.setAlphaComponent(onSurface, 166),
        )
        val accent = MaterialColors.getColor(this, com.google.android.material.R.attr.colorSecondary, "#0B57D0".toColorInt())
        val onAccent = MaterialColors.getColor(
            this,
            com.google.android.material.R.attr.colorOnSecondary,
            if (ColorUtils.calculateLuminance(accent) > 0.5) Color.BLACK else Color.WHITE,
        )

        root.findViewById<MaterialCardView>(R.id.icon_styles_summary_card)
            ?.setCardBackgroundColor(resolveSurfaceContainer(high = true))
        root.findViewById<MaterialCardView>(R.id.icon_styles_settings_card)
            ?.setCardBackgroundColor(resolveSurfaceContainer(high = false))

        root.findViewById<MaterialToolbar>(R.id.icon_styles_toolbar)?.setNavigationOnClickListener {
            finish()
        }
        root.findViewById<MaterialTextView>(R.id.icon_styles_active)?.setTextColor(onSurface)
        root.findViewById<MaterialTextView>(R.id.icon_styles_status)?.setTextColor(onSurfaceVariant)

        root.findViewById<MaterialTextView>(R.id.icon_styles_restore_title)?.setTextColor(onSurface)
        root.findViewById<MaterialTextView>(R.id.icon_styles_restore_hint)?.setTextColor(onSurfaceVariant)
        root.findViewById<MaterialTextView>(R.id.icon_styles_refresh_title)?.setTextColor(onSurface)
        root.findViewById<MaterialTextView>(R.id.icon_styles_refresh_summary)?.setTextColor(onSurfaceVariant)
        root.findViewById<AppCompatImageView>(R.id.icon_styles_refresh_chevron)?.imageTintList =
            ColorStateList.valueOf(onSurfaceVariant)
        root.findViewById<MaterialTextView>(R.id.icon_styles_diagnostics_title)?.setTextColor(onSurface)
        root.findViewById<AppCompatImageView>(R.id.icon_styles_diagnostics_chevron)?.imageTintList =
            ColorStateList.valueOf(onSurfaceVariant)

        root.findViewById<MaterialCardView>(R.id.icon_styles_refresh_card)
            ?.setCardBackgroundColor(resolveSurfaceContainer(high = true))
        root.findViewById<MaterialTextView>(R.id.icon_styles_refresh_card_title)?.setTextColor(onSurface)
        root.findViewById<MaterialTextView>(R.id.icon_styles_refresh_card_message)?.setTextColor(onSurfaceVariant)
        root.findViewById<AppCompatImageView>(R.id.icon_styles_refresh_card_dismiss)?.apply {
            imageTintList = ColorStateList.valueOf(onSurfaceVariant)
            setOnClickListener { dismissLauncherRefresh() }
        }

        val scrollView = root.findViewById<View>(R.id.icon_styles_scroll)
        ViewCompat.setOnApplyWindowInsetsListener(scrollView) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.navigationBars() or WindowInsetsCompat.Type.displayCutout(),
            )
            v.updatePadding(
                left = 16.dpToPx + bars.left,
                right = 16.dpToPx + bars.right,
            )
            insets
        }
        val footer = root.findViewById<View>(R.id.icon_styles_footer)
        ViewCompat.setOnApplyWindowInsetsListener(footer) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.navigationBars() or WindowInsetsCompat.Type.displayCutout(),
            )
            v.updatePadding(
                left = 16.dpToPx + bars.left,
                right = 16.dpToPx + bars.right,
                bottom = 16.dpToPx + bars.bottom,
            )
            insets
        }
        val restoreSwitch = root.findViewById<SwitchMaterial>(R.id.icon_styles_restore_switch)
        restoreSwitch?.setOnCheckedChangeListener { _, isChecked ->
            val current = state ?: return@setOnCheckedChangeListener
            if (current.autoRestore != isChecked) {
                IconUpdates.dispatch(this) { IconUpdates.setRestore(it, isChecked) }
            }
        }
        root.findViewById<View>(R.id.icon_styles_restore_row)?.setOnClickListener {
            restoreSwitch?.toggle()
        }
        root.findViewById<View>(R.id.icon_styles_refresh_row)?.setOnClickListener {
            if (state?.busy != true) openLauncherRefresh(fromRelayCard = false)
        }
        root.findViewById<View>(R.id.icon_styles_diagnostics_row)?.setOnClickListener {
            openDiagnosticsDialog()
        }
        val btnStates = arrayOf(
            intArrayOf(-android.R.attr.state_enabled),
            intArrayOf(),
        )
        val btnBgCsl = ColorStateList(
            btnStates,
            intArrayOf(ColorUtils.setAlphaComponent(onSurface, 31), accent),
        )
        val btnTextCsl = ColorStateList(
            btnStates,
            intArrayOf(ColorUtils.setAlphaComponent(onSurface, 97), onAccent),
        )
        root.findViewById<MaterialButton>(R.id.icon_styles_apply_btn)?.apply {
            backgroundTintList = btnBgCsl
            setTextColor(btnTextCsl)
            setOnClickListener { applySelection() }
        }
        root.findViewById<MaterialButton>(R.id.icon_styles_refresh_card_btn)?.apply {
            backgroundTintList = btnBgCsl
            setTextColor(btnTextCsl)
            setOnClickListener { openLauncherRefresh(fromRelayCard = true) }
        }
    }

    private fun bindMaterial3State(screen: SystemIconsState) {
        if (styleAtCreate.usesMiuixShell || !::hostView.isInitialized) return
        hostView.findViewById<MaterialTextView>(R.id.icon_styles_active)?.text = screen.active
        val refreshUi = screen.launcherRefresh
        val showRelay = refreshUi?.showRelayCard == true
        hostView.findViewById<MaterialTextView>(R.id.icon_styles_status)?.apply {
            isVisible = !showRelay && screen.status.isNotBlank()
            text = screen.status
        }

        val restoreSwitch = hostView.findViewById<SwitchMaterial>(R.id.icon_styles_restore_switch)
        restoreSwitch?.isEnabled = !screen.busy
        if (restoreSwitch != null && restoreSwitch.isChecked != screen.autoRestore) {
            restoreSwitch.isChecked = screen.autoRestore
        }
        hostView.findViewById<View>(R.id.icon_styles_restore_row)?.apply {
            isEnabled = !screen.busy
            isClickable = !screen.busy
            alpha = if (screen.busy) 0.5f else 1f
        }

        val hasRefreshRow = refreshUi != null
        hostView.findViewById<View>(R.id.icon_styles_refresh_row)?.apply {
            isVisible = hasRefreshRow
            isEnabled = !screen.busy
            isClickable = !screen.busy
            alpha = if (screen.busy) 0.5f else 1f
        }
        if (refreshUi != null) {
            hostView.findViewById<MaterialTextView>(R.id.icon_styles_refresh_summary)?.text =
                refreshUi.entrySummary
        }
        hostView.findViewById<View>(R.id.icon_styles_refresh_divider)?.isVisible = hasRefreshRow

        val applyBtn = hostView.findViewById<MaterialButton>(R.id.icon_styles_apply_btn)
        applyBtn?.apply {
            isVisible = !showRelay
            text = screen.action
            isEnabled = screen.canApply
        }
        hostView.findViewById<View>(R.id.icon_styles_refresh_card)?.isVisible = showRelay
        if (refreshUi != null && showRelay) {
            hostView.findViewById<MaterialTextView>(R.id.icon_styles_refresh_card_title)?.text = refreshUi.title
            hostView.findViewById<MaterialTextView>(R.id.icon_styles_refresh_card_message)?.text =
                refreshUi.message
            hostView.findViewById<MaterialButton>(R.id.icon_styles_refresh_card_btn)?.apply {
                isVisible = refreshUi.canOpenDirectly
                text = refreshUi.openAction
            }
        }

        val selectableSystems = screen.systems.filterNot { it.automatic }
        val optionsKey = buildString {
            append(screen.selected).append('|')
            append(screen.currentKey).append('|')
            append(screen.recommendedKey).append('|')
            append(screen.busy).append('|')
            selectableSystems.forEach { append(it.key).append(',') }
        }
        if (optionsKey == lastMaterialOptionsKey) return
        lastMaterialOptionsKey = optionsKey

        val container = hostView.findViewById<LinearLayout>(R.id.icon_styles_options) ?: return
        container.removeAllViews()
        val inflater = LayoutInflater.from(this)
        val onSurface = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurface, Color.BLACK)
        val accent = MaterialColors.getColor(this, com.google.android.material.R.attr.colorSecondary, "#0B57D0".toColorInt())
        val cardBgNormal = resolveSurfaceContainer(high = false)
        val cardBgSelected = resolveSecondaryContainer(accent)

        selectableSystems.forEach { system ->
            val card = inflater.inflate(R.layout.item_icon_style_option_m3, container, false) as MaterialCardView
            val isSelected = system.key == screen.selected
            val isCurrent = system.key == screen.currentKey
            val isRecommended = system.key == screen.recommendedKey

            card.setCardBackgroundColor(if (isSelected) cardBgSelected else cardBgNormal)
            card.strokeWidth = if (isSelected) 2.dpToPx else 0
            card.strokeColor = if (isSelected) accent else Color.TRANSPARENT
            card.isEnabled = !screen.busy
            card.isClickable = !screen.busy
            card.alpha = if (screen.busy) 0.65f else 1f
            card.setOnClickListener { if (state?.busy != true) choose(system) }

            card.findViewById<MaterialTextView>(R.id.style_option_title)?.apply {
                text = system.label
                setTextColor(if (isSelected) accent else onSurface)
            }
            val tagView = card.findViewById<MaterialTextView>(R.id.style_option_tag)
            val tagText = when {
                isCurrent -> getString(R.string.icon_in_use)
                isRecommended -> getString(R.string.icon_device_match_tag)
                else -> null
            }
            tagView?.isVisible = !tagText.isNullOrBlank()
            if (!tagText.isNullOrBlank()) {
                tagView?.text = tagText
                tagView?.setTextColor(accent)
            }

            card.findViewById<MaterialRadioButton>(R.id.style_option_radio)?.isChecked = isSelected

            val previewRow = card.findViewById<LinearLayout>(R.id.style_option_previews)
            previewRow?.removeAllViews()
            val iconSize = 40.dpToPx
            val gap = 12.dpToPx
            system.preview.take(5).forEachIndexed { idx, resName ->
                val resId = drawableRes(resName)
                if (resId != 0) {
                    val img = AppCompatImageView(this).apply {
                        scaleType = ImageView.ScaleType.FIT_CENTER
                        setImageResource(resId)
                    }
                    previewRow?.addView(
                        img,
                        LinearLayout.LayoutParams(iconSize, iconSize).apply {
                            if (idx > 0) marginStart = gap
                        },
                    )
                }
            }
            container.addView(card)
        }
    }

    private fun clearDialogStates() {
        showGuide = false
        diagnostics = null
        showManualRefresh = false
    }

    private fun openGuideDialog() {
        clearDialogStates()
        showGuide = true
        if (!styleAtCreate.usesMiuixShell) showMaterial3GuideDialog()
    }

    private fun openDiagnosticsDialog() {
        clearDialogStates()
        val text = details()
        diagnostics = text
        if (!styleAtCreate.usesMiuixShell) showMaterial3DiagnosticsDialog(text)
    }

    private fun showMaterial3GuideDialog() {
        m3Dialog?.dismiss()
        lateinit var dialog: AlertDialog
        dialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.icon_guide_title)
            .setMessage(R.string.icon_guide_text)
            .setNegativeButton(android.R.string.cancel) { _, _ -> dismissPermissionGuide() }
            .setPositiveButton(R.string.icon_guide_action) { _, _ -> openSettings() }
            .setOnCancelListener { dismissPermissionGuide() }
            .setOnDismissListener {
                if (m3Dialog === dialog) {
                    m3Dialog = null
                    showGuide = false
                }
            }
            .create()
        m3Dialog = dialog
        dialog.show()
    }

    private fun dismissPermissionGuide() {
        showGuide = false
        if (launchedFromRestorePrompt) {
            IconUpdates.dismissPendingRestoreForCurrentVersion(this)
        }
    }

    private fun showMaterial3DiagnosticsDialog(text: String) {
        m3Dialog?.dismiss()
        lateinit var dialog: AlertDialog
        dialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.icon_diagnostics)
            .setMessage(text)
            .setNegativeButton(R.string.icon_copy_details) { _, _ ->
                getSystemService(ClipboardManager::class.java)?.setPrimaryClip(
                    ClipData.newPlainText(getString(R.string.icon_styles), text),
                )
                diagnostics = null
            }
            .setPositiveButton(android.R.string.ok) { _, _ -> diagnostics = null }
            .setOnDismissListener {
                if (m3Dialog === dialog) {
                    m3Dialog = null
                    diagnostics = null
                }
            }
            .create()
        m3Dialog = dialog
        dialog.show()
    }

    private fun showMaterial3ManualRefreshDialog(text: String) {
        m3Dialog?.dismiss()
        lateinit var dialog: AlertDialog
        dialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.icon_refresh_manual_dialog_title)
            .setMessage(text)
            .setPositiveButton(android.R.string.ok) { _, _ -> showManualRefresh = false }
            .setOnDismissListener {
                if (m3Dialog === dialog) {
                    m3Dialog = null
                    showManualRefresh = false
                }
            }
            .create()
        m3Dialog = dialog
        dialog.show()
    }

    private fun currentRefreshEnv(): LauncherRefreshEnvironment =
        refreshEnv ?: LauncherRefreshResolver.resolve(this).also { refreshEnv = it }

    private fun manualRefreshSteps(family: LauncherRefreshFamily): String = when (family) {
        LauncherRefreshFamily.COLOROS -> getString(R.string.icon_refresh_manual_coloros)
        LauncherRefreshFamily.ORIGINOS -> getString(R.string.icon_refresh_manual_originos)
        LauncherRefreshFamily.HYPERCHANGER -> getString(R.string.icon_refresh_manual_hyperchanger)
        LauncherRefreshFamily.GIP -> getString(R.string.icon_refresh_manual_gip)
        LauncherRefreshFamily.HYPEROS -> getString(R.string.icon_refresh_manual_hyperos)
        LauncherRefreshFamily.NONE -> ""
    }

    private fun refreshGuideText(family: LauncherRefreshFamily): String = when (family) {
        LauncherRefreshFamily.COLOROS,
        LauncherRefreshFamily.ORIGINOS,
        -> getString(R.string.icon_refresh_guide)
        LauncherRefreshFamily.HYPERCHANGER -> getString(R.string.icon_refresh_guide_hyperchanger)
        LauncherRefreshFamily.GIP -> getString(R.string.icon_refresh_guide_gip)
        LauncherRefreshFamily.HYPEROS,
        LauncherRefreshFamily.NONE,
        -> manualRefreshSteps(family)
    }

    private fun refreshOpenAction(family: LauncherRefreshFamily): String = when (family) {
        LauncherRefreshFamily.COLOROS,
        LauncherRefreshFamily.ORIGINOS,
        -> getString(R.string.icon_refresh_open_settings)
        LauncherRefreshFamily.HYPERCHANGER -> getString(R.string.icon_refresh_open_hyperchanger)
        LauncherRefreshFamily.GIP -> getString(R.string.icon_refresh_open_gip)
        LauncherRefreshFamily.HYPEROS,
        LauncherRefreshFamily.NONE,
        -> ""
    }

    private fun refreshEntrySummary(family: LauncherRefreshFamily): String = when (family) {
        LauncherRefreshFamily.COLOROS,
        LauncherRefreshFamily.ORIGINOS,
        -> getString(R.string.icon_refresh_entry_summary)
        LauncherRefreshFamily.HYPERCHANGER -> getString(R.string.icon_refresh_entry_summary_hyperchanger)
        LauncherRefreshFamily.GIP -> getString(R.string.icon_refresh_entry_summary_gip)
        LauncherRefreshFamily.HYPEROS -> getString(R.string.icon_refresh_entry_summary_hyperos)
        LauncherRefreshFamily.NONE -> ""
    }

    private fun acknowledgeRefresh(seq: Long) {
        if (seq <= 0L) return
        if (seq > localRefreshAckSeq) localRefreshAckSeq = seq
        IconUpdates.dispatch(this) { IconUpdates.acknowledgeLauncherRefresh(it, seq) }
    }

    private fun dismissLauncherRefresh() {
        val seq = IconUpdates.pendingRefreshSeq(this)
        if (seq > 0L) acknowledgeRefresh(seq)
        render()
    }

    private fun openLauncherRefresh(fromRelayCard: Boolean) {
        val nowMono = SystemClock.elapsedRealtime()
        if (nowMono - lastRefreshLaunchMonoMs < REFRESH_LAUNCH_DEBOUNCE_MS) return
        val env = currentRefreshEnv()
        if (env.family == LauncherRefreshFamily.NONE) return
        val manualText = manualRefreshSteps(env.family)
        val seqToAck = IconUpdates.pendingRefreshSeq(this)
        if (env.canOpenSettings && !(fromRelayCard && launchFallbackToManual)) {
            if (LauncherRefreshResolver.tryLaunch(this, env.launchableTargets)) {
                lastRefreshLaunchMonoMs = nowMono
                if (seqToAck > 0L) pendingRefreshAckOnStop = seqToAck
                return
            }
            launchFallbackToManual = true
        }
        if (fromRelayCard) {
            launchFallbackToManual = true
            render()
        } else {
            render()
            clearDialogStates()
            showManualRefresh = true
            if (!styleAtCreate.usesMiuixShell) showMaterial3ManualRefreshDialog(manualText)
        }
    }

    private fun normalizeSelectable(key: String?): IconSystem? =
        installed.byKey[key]?.takeUnless { it.automatic }

    private fun wanted(): IconSystem =
        listOf("queuedSystem", "targetSystem", "pendingRestore", "retrySystem", "preferredSystem")
            .firstNotNullOfOrNull { normalizeSelectable(prefs.getString(it, null)) }
            ?: installed.activeSystem

    private fun applySelection() {
        when {
            queued -> IconUpdates.dispatch(this, action = IconUpdates::cancel)
            needsInstall && !IconUpdates.allowed(this) -> openGuideDialog()
            else -> submit()
        }
    }

    private val needsInstall get() = selected.profile != installed.profile

    private fun choose(system: IconSystem, message: String? = null) {
        selected = system
        editing = true
        notice = message
        if (queued) {
            IconUpdates.dispatch(this) { c ->
                if (IconUpdates.prefs(c).contains("queuedSystem")) IconUpdates.request(c, system.key)
            }
        }
        render()
    }

    private fun submit() {
        val target = selected.key
        if (target == installed.activeKey || submitted || submitInFlight) return
        submitted = true
        submitInFlight = true
        editing = false
        notice = null
        render()
        IconUpdates.dispatch(
            this,
            done = {
                hostView.post {
                    if (isFinishing || isDestroyed) return@post
                    submitInFlight = false
                    if (submitted && !prefs.contains("session")) {
                        submitted = false
                        refresh()
                    }
                }
            },
        ) { IconUpdates.request(it, target) }
    }

    @Composable
    private fun Dialogs() {
        OblatumDialog(
            show = showGuide,
            title = getString(R.string.icon_guide_title),
            message = getString(R.string.icon_guide_text),
            secondary = getString(android.R.string.cancel),
            onSecondary = ::dismissPermissionGuide,
            primary = getString(R.string.icon_guide_action),
            onPrimary = ::openSettings,
            onDismiss = ::dismissPermissionGuide,
        )
        val text = diagnostics
        OblatumDialog(
            show = text != null,
            title = getString(R.string.icon_diagnostics),
            message = text.orEmpty(),
            secondary = getString(R.string.icon_copy_details),
            onSecondary = {
                getSystemService(ClipboardManager::class.java)?.setPrimaryClip(
                    ClipData.newPlainText(getString(R.string.icon_styles), text),
                )
                diagnostics = null
            },
            primary = getString(android.R.string.ok),
            onPrimary = { diagnostics = null },
            onDismiss = { diagnostics = null },
        )
        val manualText = if (showManualRefresh) manualRefreshSteps(currentRefreshEnv().family) else ""
        OblatumDialog(
            show = showManualRefresh && manualText.isNotBlank(),
            title = getString(R.string.icon_refresh_manual_dialog_title),
            message = manualText,
            primary = getString(android.R.string.ok),
            onPrimary = { showManualRefresh = false },
            onDismiss = { showManualRefresh = false },
        )
    }

    private fun openSettings() {
        showGuide = false
        if (Build.VERSION.SDK_INT < 26) return
        returningFromSettings = true
        try {
            startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, "package:$packageName".toUri()))
        } catch (_: RuntimeException) {
            returningFromSettings = false
            notice = getString(R.string.icon_settings_error)
            render()
        }
    }

    override fun onResume() {
        super.onResume()
        if (!::hostView.isInitialized) return
        resumed = true
        IconUpdates.attachHost(this)
        launcherEntriesCache = null
        refreshEnv = LauncherRefreshResolver.resolve(this)
        // If an OEM permission overlay only paused (without stopping) this activity and the user
        // cancelled it, clear the pending stop-ack without dismissing the relay card.
        pendingRefreshAckOnStop = 0L
        prefs.registerOnSharedPreferenceChangeListener(this)
        IconUpdates.dispatch(this, action = IconUpdates::reconcile)
        if (!submitInFlight) submitted = false
        if (!refresh()) return
        if (returningFromSettings) {
            returningFromSettings = false
            if (IconUpdates.allowed(this)) submit() else {
                notice = getString(R.string.icon_denied)
                if (launchedFromRestorePrompt) {
                    IconUpdates.dismissPendingRestoreForCurrentVersion(this)
                }
                render()
            }
        } else if (autoApplyPending) {
            autoApplyPending = false
            // Never route through applySelection() when already queued — that branch cancels the queue!
            val alreadyQueuedTarget = prefs.getString("queuedSystem", null) == selected.key
            if (!queued && !alreadyQueuedTarget && selected.key != installed.activeKey) {
                applySelection()
            }
        }
    }

    override fun onPause() {
        resumed = false
        if (::hostView.isInitialized) {
            IconUpdates.detachHost(this)
            prefs.unregisterOnSharedPreferenceChangeListener(this)
            hostView.removeCallbacks(tick)
        }
        super.onPause()
    }

    override fun onStop() {
        if (!isChangingConfigurations && pendingRefreshAckOnStop > 0L) {
            val ackSeq = pendingRefreshAckOnStop
            pendingRefreshAckOnStop = 0L
            acknowledgeRefresh(ackSeq)
        }
        super.onStop()
    }

    override fun onDestroy() {
        if (::hostView.isInitialized) {
            hostView.removeCallbacks(tick)
        }
        m3Dialog?.dismiss()
        m3Dialog = null
        super.onDestroy()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        if (::selected.isInitialized) {
            outState.putString("selection", selected.key)
            outState.putBoolean("settings", returningFromSettings)
            outState.putLong("refreshAckOnStop", pendingRefreshAckOnStop)
            outState.putLong("localRefreshAckSeq", localRefreshAckSeq)
            outState.putLong("lastPendingRefreshSeq", lastObservedPendingRefreshSeq)
            outState.putBoolean("launchFallbackToManual", launchFallbackToManual)
            outState.putBoolean("fromRestore", launchedFromRestorePrompt)
            outState.putBoolean("editing", editing)
            outState.putBoolean("guide", showGuide)
            outState.putBoolean("details", diagnostics != null)
            outState.putBoolean("manualRefresh", showManualRefresh)
        }
        super.onSaveInstanceState(outState)
    }

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences, key: String?) {
        if (key != "revision" || !resumed || isFinishing || isDestroyed) return
        if (!submitInFlight) submitted = false
        notice = null
        refresh()
    }

    private fun refresh(): Boolean {
        val now = runCatching { InstalledIcons(this) }.getOrElse {
            hostView.removeCallbacks(tick)
            Toast.makeText(this, R.string.icon_read_error, Toast.LENGTH_LONG).show()
            finish()
            return false
        }
        val changed = installed.activeKey != now.activeKey || queued && !prefs.contains("queuedSystem")
        installed = now
        if (changed || (!editing && !submitInFlight)) {
            editing = false
            selected = wanted()
        }
        render()
        return true
    }

    private val tick = object : Runnable {
        override fun run() {
            if (!resumed || isFinishing || isDestroyed) return
            if (queued && IconUpdates.waitMs(this@IconStylesActivity) == 0L) {
                IconUpdates.dispatch(this@IconStylesActivity, action = IconUpdates::runDue)
            } else if (prefs.contains("session")) {
                IconUpdates.dispatch(this@IconStylesActivity, action = IconUpdates::reconcile)
            }
            render()
        }
    }

    private fun render() {
        val busy = submitted || prefs.contains("session")
        queued = prefs.contains("queuedSystem")
        val effectiveCurrent = installed.activeKey
        val changed = selected.key != effectiveCurrent
        val delay = if (needsInstall) IconUpdates.waitMs(this) else 0L
        val current = installed.activeSystem
        val action = when {
            busy -> getString(R.string.icon_waiting)
            queued -> getString(R.string.icon_cancel_queue)
            !changed -> getString(R.string.icon_in_use)
            delay > 0 && IconUpdates.allowed(this) -> getString(R.string.icon_save_for_later, selected.title)
            else -> getString(R.string.icon_apply_selection, selected.title)
        }
        val env = currentRefreshEnv()
        val pendingRefreshSeq = IconUpdates.pendingRefreshSeq(this)
        if (pendingRefreshSeq != lastObservedPendingRefreshSeq) {
            lastObservedPendingRefreshSeq = pendingRefreshSeq
            launchFallbackToManual = false
        }
        val ackSeq = maxOf(IconUpdates.refreshAckSeq(this), localRefreshAckSeq)
        val showRelayCard = LauncherRefreshPolicy.shouldShowRefreshRelay(
            family = env.family,
            busy = busy,
            queued = queued,
            selectionChanged = changed,
            pendingRefreshSeq = pendingRefreshSeq,
            refreshAckSeq = ackSeq,
            hasSuccessStatus = IconUpdates.hasSuccessStatus(this),
        )
        val showingStoredStatus = prefs.contains("status") && !editing
        val message = when {
            busy -> getString(R.string.icon_waiting)
            queued -> getString(R.string.icon_status_queued, (delay + 999L) / 1000L, selected.title)
            notice != null -> notice
            showingStoredStatus -> IconUpdates.status(this)
            !changed -> getString(R.string.icon_status_hint)
            selected.profile == DEFAULT_SYSTEM -> getString(R.string.icon_status_reset)
            else -> {
                val count = matchingChanges(current, selected).size
                if (count == 0) getString(R.string.icon_status_nomatch)
                else getString(R.string.icon_status_match, count)
            }
        }
        val addingOnly = !needsInstall || installed.plan(selected.key).addingOnly
        val canAttachRefreshHint = env.family != LauncherRefreshFamily.NONE &&
            !busy && !queued && changed && needsInstall && notice == null && !showingStoredStatus
        val messageWithHint = if (canAttachRefreshHint && addingOnly && !message.isNullOrBlank()) {
            val noteRes = when (env.family) {
                LauncherRefreshFamily.COLOROS,
                LauncherRefreshFamily.ORIGINOS,
                -> R.string.icon_status_refresh_note
                LauncherRefreshFamily.HYPERCHANGER,
                LauncherRefreshFamily.GIP,
                LauncherRefreshFamily.HYPEROS,
                LauncherRefreshFamily.NONE,
                -> R.string.icon_status_refresh_note_reapply
            }
            getString(noteRes, message)
        } else {
            message
        }
        val status = if (!busy && needsInstall && !addingOnly) {
            val closeRes = when {
                !canAttachRefreshHint -> R.string.icon_may_close
                env.family == LauncherRefreshFamily.COLOROS ||
                    env.family == LauncherRefreshFamily.ORIGINOS -> R.string.icon_may_close_refresh_settings
                else -> R.string.icon_may_close_refresh
            }
            getString(closeRes, messageWithHint.orEmpty())
        } else messageWithHint.orEmpty()
        val launcherRefresh = if (env.family == LauncherRefreshFamily.NONE) {
            null
        } else {
            val canOpen = env.canOpenSettings && !launchFallbackToManual
            LauncherRefreshUi(
                title = getString(R.string.icon_refresh_applied_title, current.title),
                message = if (canOpen) refreshGuideText(env.family) else manualRefreshSteps(env.family),
                openAction = refreshOpenAction(env.family),
                entrySummary = refreshEntrySummary(env.family),
                canOpenDirectly = canOpen,
                showRelayCard = showRelayCard,
            )
        }
        val recommended = installed.systems.recommended(Build.MANUFACTURER, Build.BRAND)
            ?.takeUnless { it.automatic }
            ?.key
        val nextState = SystemIconsState(
            systems = installed.systems,
            selected = selected.key,
            currentKey = effectiveCurrent,
            recommendedKey = recommended,
            active = getString(R.string.icon_active, current.title),
            status = status,
            action = action,
            canApply = !busy && (queued || changed),
            busy = busy,
            autoRestore = IconUpdates.autoRestoreEnabled(this),
            launcherRefresh = launcherRefresh,
        )
        state = nextState
        bindMaterial3State(nextState)

        hostView.removeCallbacks(tick)
        if (resumed && (queued || prefs.contains("session") || (!busy && changed && delay > 0))) {
            hostView.postDelayed(tick, 1000L)
        }
    }

    @Suppress("DEPRECATION")
    private fun installedLauncherEntries(): Set<String> {
        launcherEntriesCache?.let { return it }
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = runCatching {
            packageManager.queryIntentActivities(intent, 0)
                .mapNotNull { it.activityInfo }
                .map { ComponentName(it.packageName, it.name).flattenToString() }
                .toSet()
        }.getOrDefault(emptySet())
        launcherEntriesCache = resolved
        return resolved
    }

    private data class MatchedSlotChange(
        val slot: String,
        val component: String,
        val actual: String,
        val target: String,
    )

    private fun matchingChanges(active: IconSystem, targetSystem: IconSystem): List<MatchedSlotChange> {
        val installedEntries = installedLauncherEntries()
        val activeMap = active.icons.associate { it.alias to it.variant }
        val targetMap = targetSystem.icons.associate { it.alias to it.variant }
        val allComponents = installed.systems.flatMap { it.icons }.distinctBy { it.component }
        return allComponents.mapNotNull { icon ->
            if (icon.component !in installedEntries) return@mapNotNull null
            val actual = activeMap[icon.alias] ?: icon.standard
            val target = targetMap[icon.alias] ?: icon.standard
            if (actual == target) return@mapNotNull null
            MatchedSlotChange(icon.slot, icon.component, actual, target)
        }
    }

    private fun details(): String {
        val active = installed.activeSystem
        val installedEntries = installedLauncherEntries()
        val activeMap = active.icons.associate { it.alias to it.variant }
        val targetMap = selected.icons.associate { it.alias to it.variant }
        val allComponents = installed.systems.flatMap { it.icons }.distinctBy { it.component }
        val slotCount = allComponents.map { it.slot }.distinct().size
        val matched = allComponents
            .filter { it.component in installedEntries }
            .sortedWith(compareBy({ it.slot }, { it.component }))
        val env = currentRefreshEnv()
        val noneShort = getString(R.string.icon_details_none_short)
        return buildString {
            appendLine("${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE}")
            appendLine(getString(R.string.icon_active, active.label))
            appendLine(getString(R.string.icon_details_launcher, env.defaultHomePackage ?: noneShort))
            appendLine(
                getString(
                    R.string.icon_details_refresh,
                    env.family.diagName,
                    env.primaryTargetId ?: noneShort,
                ),
            )
            appendLine(
                getString(
                    R.string.icon_details_splits,
                    LauncherRefreshPolicy.formatActiveSplitLayers(installed.splitNames) ?: noneShort,
                ),
            )
            appendLine(getString(R.string.icon_details_summary, matched.size, slotCount))
            if (matched.isEmpty()) {
                appendLine()
                appendLine(getString(R.string.icon_details_none))
            } else {
                for (icon in matched) {
                    val actual = activeMap[icon.alias] ?: icon.standard
                    val target = targetMap[icon.alias] ?: icon.standard
                    appendLine()
                    appendLine("[${icon.slot}] $actual → $target")
                    appendLine(icon.component)
                }
            }
            appendLine()
            append(getString(R.string.icon_details_hint))
        }
    }

    companion object {
        const val EXTRA_AUTO_APPLY_SYSTEM = "auto_apply_system"
        private const val REFRESH_LAUNCH_DEBOUNCE_MS = 600L
    }
}
