package com.oblatum.iconpack.variants

import java.util.Locale

internal enum class LauncherRefreshFamily(val diagName: String) {
    NONE("standard"),
    COLOROS("ColorOS"),
    ORIGINOS("OriginOS"),
    HYPERCHANGER("HyperChanger"),
    GIP("GlobalIconPack"),
    HYPEROS("HyperOS"),
}

internal data class RefreshTargetSpec(
    val id: String,
    val action: String?,
    val packageName: String,
    val className: String? = null,
    val category: String? = null,
    val includePackageExtra: Boolean = false,
    val extras: Map<String, String> = emptyMap(),
    val newTask: Boolean = true,
)

internal data class ResolvedActivityCandidate(
    val packageName: String,
    val className: String,
    val exported: Boolean,
    val permission: String?,
    val appEnabled: Boolean,
    val componentEnabled: Boolean,
)

/**
 * Pure policy for deciding when the active default HOME launcher caches third-party icon packs
 * across in-place split updates (ColorOS / OriginOS / HyperOS) and which safe candidate intents
 * to probe.
 */
internal object LauncherRefreshPolicy {
    private val COLOROS_EXPLICIT_HOME = setOf(
        "com.oppo.launcher",
        "com.oplus.launcher",
    )
    private const val COLOROS_SHARED_HOME = "com.android.launcher"
    internal const val COLOROS_UXDESIGN_PACKAGE = "com.oplus.uxdesign"
    private val COLOROS_BRANDS = setOf("oppo", "oneplus", "realme")

    internal const val ORIGINOS_HOME_PACKAGE = "com.bbk.launcher2"
    internal const val HYPEROS_HOME_PACKAGE = "com.miui.home"
    internal const val HYPERCHANGER_PACKAGE = "btm.m.os4.systemuihook"
    internal const val GIP_PACKAGE = "com.richardluo.globalIconPack"

    private val GIP_STOCK_HOMES = setOf(
        "com.google.android.apps.nexuslauncher",
        "com.sec.android.app.launcher",
        "com.huawei.android.launcher",
        "com.hihonor.android.launcher",
        "com.android.launcher3",
        "com.sonymobile.home",
    )

    private const val SPLIT_LAYER_PREFIX = "config.ob_system.l"
    private const val ACTION_MAIN = "android.intent.action.MAIN"
    private const val CATEGORY_LAUNCHER = "android.intent.category.LAUNCHER"
    private const val SAFER_INTENTS_MIN_SDK = 35

    /**
     * Identify whether the active default HOME launcher requires a manual reapply to flush its
     * icon cache. Uses the resolved default HOME launcher package first so users running
     * third-party launchers (Nova, Lawnchair, etc.) are never misclassified.
     */
    fun detectFamily(
        defaultHomePackage: String?,
        installedPackages: Set<String>,
        manufacturer: String,
        brand: String,
    ): LauncherRefreshFamily {
        val home = defaultHomePackage?.trim()?.takeIf { it.isNotEmpty() && it != "android" }
            ?: return LauncherRefreshFamily.NONE
        if (home == HYPEROS_HOME_PACKAGE) {
            return when {
                HYPERCHANGER_PACKAGE in installedPackages -> LauncherRefreshFamily.HYPERCHANGER
                GIP_PACKAGE in installedPackages -> LauncherRefreshFamily.GIP
                else -> LauncherRefreshFamily.HYPEROS
            }
        }
        if (home == ORIGINOS_HOME_PACKAGE) return LauncherRefreshFamily.ORIGINOS
        if (home in COLOROS_EXPLICIT_HOME) return LauncherRefreshFamily.COLOROS
        if (home == COLOROS_SHARED_HOME) {
            val hasUxDesign = COLOROS_UXDESIGN_PACKAGE in installedPackages
            val isOplusBrand = manufacturer.trim().lowercase(Locale.ROOT) in COLOROS_BRANDS ||
                brand.trim().lowercase(Locale.ROOT) in COLOROS_BRANDS
            if (hasUxDesign || isOplusBrand) return LauncherRefreshFamily.COLOROS
        }
        if (home in GIP_STOCK_HOMES && GIP_PACKAGE in installedPackages) {
            return LauncherRefreshFamily.GIP
        }
        return LauncherRefreshFamily.NONE
    }

    /**
     * Ordered candidate targets for opening the OEM icon-style page or system icon-pack helper.
     *
     * Action-qualified intents are ordered ahead of bare component intents to comply with
     * Android 15+ Safer Intents (BLOCK_UNMATCHED_INTENTS). System-permission-guarded actions
     * such as com.oplus.uxdesign.personal.ACTION_LAUNCH_PERSONAL are intentionally excluded.
     */
    fun candidateTargets(family: LauncherRefreshFamily): List<RefreshTargetSpec> = when (family) {
        LauncherRefreshFamily.NONE,
        LauncherRefreshFamily.HYPEROS,
        -> emptyList()
        LauncherRefreshFamily.COLOROS -> listOf(
            RefreshTargetSpec(
                id = "coloros_ux_guide_component",
                action = "com.oplus.uxdesign.icon.ACTION_UX_GUIDE_ACTIVITY",
                packageName = COLOROS_UXDESIGN_PACKAGE,
                className = "com.oplus.uxdesign.icon.UxIconStyleActivity",
            ),
            RefreshTargetSpec(
                id = "coloros_ux_guide_action",
                action = "com.oplus.uxdesign.icon.ACTION_UX_GUIDE_ACTIVITY",
                packageName = COLOROS_UXDESIGN_PACKAGE,
            ),
            RefreshTargetSpec(
                id = "coloros_ux_component_fallback",
                action = null,
                packageName = COLOROS_UXDESIGN_PACKAGE,
                className = "com.oplus.uxdesign.icon.UxIconStyleActivity",
            ),
        )
        LauncherRefreshFamily.ORIGINOS -> listOf(
            RefreshTargetSpec(
                id = "originos_icon_settings",
                action = "com.bbk.launcher2.action.ICON_SETTINGS_ACTIVITY",
                packageName = ORIGINOS_HOME_PACKAGE,
                className = "com.bbk.launcher2.settings.iconstyle.IconSettingsActivity",
            ),
            RefreshTargetSpec(
                id = "originos_icon_settings_action",
                action = "com.bbk.launcher2.action.ICON_SETTINGS_ACTIVITY",
                packageName = ORIGINOS_HOME_PACKAGE,
            ),
            RefreshTargetSpec(
                id = "originos_icon_style_deform",
                action = "com.bbk.launcher2.action.ICON_STYLE_SETTINGS_ACTIVITY",
                packageName = ORIGINOS_HOME_PACKAGE,
            ),
            // ThemeIconStyleSetting declares no CATEGORY_DEFAULT in manifest, so its explicit
            // ComponentName must be paired with its matching action.
            RefreshTargetSpec(
                id = "originos_theme_icon_style",
                action = "com.bbk.launcher2.setting_theme_icon_style",
                packageName = ORIGINOS_HOME_PACKAGE,
                className = "com.bbk.launcher2.settings.ThemeIconStyleSetting",
            ),
        )
        LauncherRefreshFamily.HYPERCHANGER -> {
            val extras = mapOf("target_page" to "DESKTOP_CUSTOM_ICON_PACKS")
            listOf(
                RefreshTargetSpec(
                    id = "hyperchanger_apply",
                    action = "btm.m.os4.systemuihook.APPLY_ICON_PACK",
                    packageName = HYPERCHANGER_PACKAGE,
                    className = "btm.m.os4.systemuihook.MainActivity",
                    includePackageExtra = true,
                    extras = extras,
                ),
                RefreshTargetSpec(
                    id = "hyperchanger_launch",
                    action = ACTION_MAIN,
                    packageName = HYPERCHANGER_PACKAGE,
                    category = CATEGORY_LAUNCHER,
                    includePackageExtra = true,
                    extras = extras,
                ),
                RefreshTargetSpec(
                    id = "hyperchanger_module_settings",
                    action = ACTION_MAIN,
                    packageName = HYPERCHANGER_PACKAGE,
                    className = "btm.m.os4.systemuihook.MainActivity",
                    category = "de.robv.android.xposed.category.MODULE_SETTINGS",
                    includePackageExtra = true,
                    extras = extras,
                ),
            )
        }
        LauncherRefreshFamily.GIP -> listOf(
            RefreshTargetSpec(
                id = "gip_apply",
                action = "com.richardluo.globalIconPack.APPLY_ICON_PACK",
                packageName = GIP_PACKAGE,
                className = "com.richardluo.globalIconPack.ui.MainActivity",
                includePackageExtra = true,
            ),
            RefreshTargetSpec(
                id = "gip_launch",
                action = ACTION_MAIN,
                packageName = GIP_PACKAGE,
                category = CATEGORY_LAUNCHER,
                includePackageExtra = true,
            ),
        )
    }

    /**
     * On Android 15+ (targetSdk 35+), cross-app explicit intents with a null action are blocked
     * by Safer Intents (`blockNullAction`) even if `resolveActivity` succeeds.
     */
    fun isTargetAllowedOnSdk(spec: RefreshTargetSpec, sdkInt: Int): Boolean =
        sdkInt < SAFER_INTENTS_MIN_SDK || !spec.action.isNullOrBlank()

    /**
     * Select the first concrete activity candidate that genuinely belongs to [spec.packageName],
     * is exported with no protecting permission, and is enabled (rejecting system
     * ResolverActivity disambiguation false positives).
     */
    fun selectFirstValidCandidate(
        spec: RefreshTargetSpec,
        candidates: List<ResolvedActivityCandidate>,
        sdkInt: Int,
    ): ResolvedActivityCandidate? {
        if (!isTargetAllowedOnSdk(spec, sdkInt)) return null
        return candidates.firstOrNull { candidate ->
            candidate.packageName == spec.packageName &&
                (spec.className == null || candidate.className == spec.className) &&
                candidate.exported &&
                candidate.permission.isNullOrBlank() &&
                candidate.appEnabled &&
                candidate.componentEnabled
        }
    }

    /**
     * Pure gate deciding whether the post-apply refresh relay card should replace the disabled
     * bottom button in the fixed footer.
     */
    fun shouldShowRefreshRelay(
        family: LauncherRefreshFamily,
        busy: Boolean,
        queued: Boolean,
        selectionChanged: Boolean,
        pendingRefreshSeq: Long,
        refreshAckSeq: Long,
        hasSuccessStatus: Boolean,
    ): Boolean =
        family != LauncherRefreshFamily.NONE &&
            !busy &&
            !queued &&
            !selectionChanged &&
            hasSuccessStatus &&
            pendingRefreshSeq > 0L &&
            pendingRefreshSeq > refreshAckSeq

    /**
     * Summarize active config.ob_system.l* split layers for diagnostics (e.g. null, "l1", "l1..l3").
     */
    fun formatActiveSplitLayers(splitNames: Collection<String>): String? {
        val layers = splitNames
            .filter { it.startsWith(SPLIT_LAYER_PREFIX) }
            .mapNotNull { it.removePrefix(SPLIT_LAYER_PREFIX).toIntOrNull() }
            .distinct()
            .sorted()
        return when {
            layers.isEmpty() -> null
            layers.size == 1 -> "l${layers.first()}"
            layers.last() - layers.first() + 1 == layers.size -> "l${layers.first()}..l${layers.last()}"
            else -> layers.joinToString(",") { "l$it" }
        }
    }
}
