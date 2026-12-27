package com.oblatum.iconpack

import android.content.Context
import androidx.core.content.pm.PackageInfoCompat
import com.oblatum.iconpack.variants.IconUpdates
import dev.jahir.blueprint.data.models.loadChangelogReleases

internal data class UpdateChangelogDecision(
    val shouldShowChangelog: Boolean,
    val versionCodeToRecord: Long,
    val changelogTitleToRecord: String?,
)

/**
 * Pure decision rule for popping the changelog once on the first launch after an app update:
 * - Never shows on a brand-new fresh install or while privacy consent has not yet been accepted.
 * - Shows on normal version-code upgrades (`currentVersionCode > savedVersionCode`).
 * - Shows on beta/channel updates where `changelog.xml`'s latest release title advances even if
 *   `versionCode` stayed unchanged (while split APK icon-style installs leave both unchanged and
 *   never trigger a false popup).
 * - Shows once when migrating from an older release that predates version tracking
 *   (`savedVersionCode <= 0` with existing prior user state such as accepted privacy consent).
 * - Never shows on downgrades, but updates the recorded baseline so a future upgrade triggers.
 */
internal fun evaluateAutoShowChangelog(
    savedVersionCode: Long,
    savedChangelogTitle: String?,
    currentVersionCode: Long,
    latestChangelogTitle: String?,
    hasPriorUserInstall: Boolean,
    hasPrivacyConsent: Boolean,
    hasChangelogContent: Boolean,
): UpdateChangelogDecision {
    val cleanLatestTitle = latestChangelogTitle?.trim()?.takeIf { it.isNotEmpty() }
    val cleanSavedTitle = savedChangelogTitle?.trim()?.takeIf { it.isNotEmpty() }
    if (currentVersionCode <= 0L) {
        return UpdateChangelogDecision(
            shouldShowChangelog = false,
            versionCodeToRecord = savedVersionCode,
            changelogTitleToRecord = cleanSavedTitle,
        )
    }

    val isUpdate = when {
        savedVersionCode > 0L -> when {
            currentVersionCode > savedVersionCode -> true
            currentVersionCode < savedVersionCode -> false
            else -> cleanSavedTitle != null && cleanLatestTitle != null && cleanLatestTitle != cleanSavedTitle
        }
        else -> hasPriorUserInstall
    }

    val shouldShow = isUpdate && hasPrivacyConsent && hasChangelogContent
    return UpdateChangelogDecision(
        shouldShowChangelog = shouldShow,
        versionCodeToRecord = currentVersionCode,
        changelogTitleToRecord = cleanLatestTitle ?: cleanSavedTitle,
    )
}

internal object ChangelogAutoShow {
    private const val PREFS_NAME = "oblatum_changelog_state"
    private const val KEY_LAST_SEEN_VERSION_CODE = "last_seen_version_code"
    private const val KEY_LAST_SEEN_CHANGELOG_TITLE = "last_seen_changelog_title"
    private const val NO_VERSION = -1L

    /**
     * Evaluates whether this launch is the first open after an update and records the current
     * version baseline atomically so rotations, recreations, and subsequent launches never repeat.
     *
     * Must only be called for normal dashboard launches (`pickerKey == 0`).
     */
    fun consumeShouldShowOnUpdate(context: Context): Boolean {
        val appCtx = context.applicationContext
        val currentVersionCode = currentAppVersionCode(appCtx)
        if (currentVersionCode <= 0L) return false

        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedVersionCode = prefs.getLong(KEY_LAST_SEEN_VERSION_CODE, NO_VERSION)
        val savedTitle = prefs.getString(KEY_LAST_SEEN_CHANGELOG_TITLE, null)

        val hasPrivacyConsent = IconUpdates.consent(appCtx)
        val iconPrefs = IconUpdates.prefs(appCtx)
        val trackedIconVersion = iconPrefs.getInt("version", 0).toLong()
        val hasPriorUserInstall = hasPrivacyConsent ||
            (trackedIconVersion in 1L until currentVersionCode)

        val releases = runCatching { appCtx.loadChangelogReleases(R.xml.changelog) }.getOrDefault(emptyList())
        val latestTitle = releases.firstOrNull()?.title

        val decision = evaluateAutoShowChangelog(
            savedVersionCode = savedVersionCode,
            savedChangelogTitle = savedTitle,
            currentVersionCode = currentVersionCode,
            latestChangelogTitle = latestTitle,
            hasPriorUserInstall = hasPriorUserInstall,
            hasPrivacyConsent = hasPrivacyConsent,
            hasChangelogContent = releases.isNotEmpty(),
        )

        if (decision.versionCodeToRecord > 0L &&
            (decision.versionCodeToRecord != savedVersionCode || decision.changelogTitleToRecord != savedTitle)
        ) {
            prefs.edit()
                .putLong(KEY_LAST_SEEN_VERSION_CODE, decision.versionCodeToRecord)
                .apply {
                    val title = decision.changelogTitleToRecord
                    if (title != null) putString(KEY_LAST_SEEN_CHANGELOG_TITLE, title)
                }
                .apply()
        }

        return decision.shouldShowChangelog
    }

    private fun currentAppVersionCode(context: Context): Long =
        runCatching {
            val pkgInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            PackageInfoCompat.getLongVersionCode(pkgInfo)
        }.getOrElse {
            BuildConfig.VERSION_CODE.toLong()
        }
}
