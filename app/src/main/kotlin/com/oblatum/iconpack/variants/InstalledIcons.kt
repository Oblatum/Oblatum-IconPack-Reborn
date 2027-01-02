package com.oblatum.iconpack.variants

import android.content.Context
import android.os.Build
import android.util.TypedValue
import com.oblatum.iconpack.R
import dev.jahir.blueprint.data.models.IconSystem
import dev.jahir.blueprint.extensions.drawableRes

/** Always requery PackageManager after a process-preserving split update. */
internal class InstalledIcons(context: Context) {
    private val pkg = context.packageName
    private val info = context.packageManager.getPackageInfo(pkg, 0)
    private val res = context.packageManager.getResourcesForApplication(checkNotNull(info.applicationInfo))

    @Suppress("DEPRECATION")
    val version = info.versionCode
    val splitNames: Set<String> = info.splitNames.orEmpty().toSet()
    val systems = IconSystem.read(res)
    val byKey = systems.associateBy { it.key }
    val profile = run {
        val paths = mutableMapOf<String, String>()
        systems.detectProfile { name ->
            paths.getOrPut(name) {
                val value = TypedValue()
                // IDs are linked into the base APK. Only their targets change in the fresh resources.
                res.getValue(context.drawableRes(name), value, true)
                checkNotNull(value.string).toString()
            }
        }
    }

    // Several static systems share the same underlying resources. Only keep
    // the label for a saved choice when its resources still match the APK.
    val current = byKey[IconUpdates.prefs(context).getString("system", null)]
        ?.takeIf { it.profile == profile }?.key ?: profile

    // Normalize legacy automatic-profile keys (e.g. emui/google/sony/vivo/nothing) to DEFAULT_SYSTEM
    // so entry cards, Home header, and IconStylesActivity always report a consistent active style.
    val activeKey: String = byKey[current]?.takeUnless { it.automatic }?.key ?: DEFAULT_SYSTEM
    val activeSystem: IconSystem = byKey[activeKey] ?: byKey.getValue(current)

    fun plan(target: String) = SplitPlan.create(
        systems.map { it.profile }.toSet(), byKey.getValue(target).profile,
        splitNames, res.getInteger(R.integer.icon_variant_layers),
        Build.VERSION.SDK_INT,
        fullInstall = IconUpdates.usesFullInstall()
    )
}
