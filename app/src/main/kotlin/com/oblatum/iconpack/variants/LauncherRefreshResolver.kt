package com.oblatum.iconpack.variants

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.os.Build
import android.util.Log

internal data class ResolvedRefreshTarget(
    val spec: RefreshTargetSpec,
    val componentName: ComponentName,
)

internal data class LauncherRefreshEnvironment(
    val defaultHomePackage: String?,
    val family: LauncherRefreshFamily,
    val launchableTargets: List<ResolvedRefreshTarget>,
) {
    val canOpenSettings: Boolean get() = launchableTargets.isNotEmpty()
    val primaryTargetId: String? get() = launchableTargets.firstOrNull()?.spec?.id
}

internal object LauncherRefreshResolver {
    private const val TAG = "LauncherRefresh"

    private val PROBED_PACKAGES = listOf(
        LauncherRefreshPolicy.COLOROS_UXDESIGN_PACKAGE,
        LauncherRefreshPolicy.HYPERCHANGER_PACKAGE,
        LauncherRefreshPolicy.GIP_PACKAGE,
    )

    fun resolve(context: Context): LauncherRefreshEnvironment {
        val pm = context.packageManager
        val homePkg = resolveDefaultHomePackage(pm)
        val installed = buildSet {
            for (pkg in PROBED_PACKAGES) {
                if (isPackageEnabled(pm, pkg)) add(pkg)
            }
        }
        val family = LauncherRefreshPolicy.detectFamily(
            defaultHomePackage = homePkg,
            installedPackages = installed,
            manufacturer = Build.MANUFACTURER.orEmpty(),
            brand = Build.BRAND.orEmpty(),
        )
        val targets = LauncherRefreshPolicy.candidateTargets(family)
            .mapNotNull { spec -> resolveTarget(pm, spec, Build.VERSION.SDK_INT) }
            .distinctBy { target ->
                LaunchDedupeKey(
                    componentName = target.componentName,
                    action = target.spec.action,
                    category = target.spec.category,
                    includePackageExtra = target.spec.includePackageExtra,
                    extras = target.spec.extras,
                )
            }
        return LauncherRefreshEnvironment(
            defaultHomePackage = homePkg,
            family = family,
            launchableTargets = targets,
        )
    }

    private data class LaunchDedupeKey(
        val componentName: ComponentName,
        val action: String?,
        val category: String?,
        val includePackageExtra: Boolean,
        val extras: Map<String, String>,
    )

    fun tryLaunch(context: Context, targets: List<ResolvedRefreshTarget>): Boolean {
        for (target in targets) {
            val intent = toLaunchIntent(context, target)
            val result = runCatching { context.startActivity(intent) }
            if (result.isSuccess) return true
            Log.w(TAG, "Could not launch refresh target ${target.spec.id}", result.exceptionOrNull())
        }
        return false
    }

    private fun resolveDefaultHomePackage(pm: PackageManager): String? {
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val info = resolveActivityCompat(pm, homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
            ?: return null
        val pkg = info.activityInfo?.packageName?.trim().orEmpty()
        return pkg.takeIf { it.isNotEmpty() && it != "android" }
    }

    private fun isPackageEnabled(pm: PackageManager, packageName: String): Boolean =
        runCatching {
            val pkgInfo = if (Build.VERSION.SDK_INT >= 33) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, 0)
            }
            pkgInfo.applicationInfo?.enabled == true
        }.getOrDefault(false)

    private fun resolveTarget(
        pm: PackageManager,
        spec: RefreshTargetSpec,
        sdkInt: Int,
    ): ResolvedRefreshTarget? {
        if (!LauncherRefreshPolicy.isTargetAllowedOnSdk(spec, sdkInt)) return null
        // Query without ComponentName whenever an action is present so PackageManager actually
        // evaluates <intent-filter> matching (catching Android 15+ Safer Intents mismatches that
        // explicit-component resolveActivity() skips).
        val queryIntent = Intent().apply {
            if (!spec.action.isNullOrBlank()) {
                action = spec.action
                if (!spec.category.isNullOrBlank()) addCategory(spec.category)
                setPackage(spec.packageName)
            } else if (!spec.className.isNullOrBlank()) {
                component = ComponentName(spec.packageName, spec.className)
            } else {
                return null
            }
        }
        val candidates = queryIntentActivitiesCompat(pm, queryIntent, flags = 0)
            .mapNotNull { it.activityInfo }
            .map { info ->
                ResolvedActivityCandidate(
                    packageName = info.packageName.orEmpty(),
                    className = info.name.orEmpty(),
                    exported = info.exported,
                    permission = info.permission,
                    appEnabled = info.applicationInfo?.enabled == true,
                    componentEnabled = isComponentActuallyEnabled(pm, info),
                )
            }
        val chosen = LauncherRefreshPolicy.selectFirstValidCandidate(spec, candidates, sdkInt)
            ?: return null
        return ResolvedRefreshTarget(
            spec = spec,
            componentName = ComponentName(chosen.packageName, chosen.className),
        )
    }

    private fun isComponentActuallyEnabled(pm: PackageManager, info: ActivityInfo): Boolean {
        val component = ComponentName(info.packageName, info.name)
        val state = runCatching { pm.getComponentEnabledSetting(component) }
            .getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
        return when (state) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER,
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED_UNTIL_USED,
            -> false
            else -> info.enabled
        }
    }

    private fun resolveActivityCompat(
        pm: PackageManager,
        intent: Intent,
        flags: Int,
    ): ResolveInfo? = runCatching {
        if (Build.VERSION.SDK_INT >= 33) {
            pm.resolveActivity(intent, PackageManager.ResolveInfoFlags.of(flags.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.resolveActivity(intent, flags)
        }
    }.getOrNull()

    private fun queryIntentActivitiesCompat(
        pm: PackageManager,
        intent: Intent,
        flags: Int,
    ): List<ResolveInfo> = runCatching {
        if (Build.VERSION.SDK_INT >= 33) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(flags.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, flags)
        }
    }.getOrDefault(emptyList())

    private fun toLaunchIntent(context: Context, target: ResolvedRefreshTarget): Intent {
        val spec = target.spec
        return Intent().apply {
            if (!spec.action.isNullOrBlank()) action = spec.action
            if (!spec.category.isNullOrBlank()) addCategory(spec.category)
            // Always bind the resolved concrete ComponentName so CATEGORY_LAUNCHER and
            // no-CATEGORY_DEFAULT targets bypass implicit MATCH_DEFAULT_ONLY filtering.
            component = target.componentName
            if (spec.includePackageExtra) {
                putExtra("packageName", context.packageName)
            }
            for ((key, value) in spec.extras) {
                putExtra(key, value)
            }
            if (spec.newTask || context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }
}
