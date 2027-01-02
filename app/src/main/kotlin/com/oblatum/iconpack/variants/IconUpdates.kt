package com.oblatum.iconpack.variants

import android.app.Activity
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageInstaller
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import androidx.annotation.StringRes
import com.oblatum.iconpack.R
import dev.jahir.blueprint.data.models.IconSystem
import java.io.File
import java.lang.ref.WeakReference
import java.util.UUID
import java.util.concurrent.Executors
import kotlin.math.abs

/**
 * One writer for user choices, delayed work and installer callbacks. An update may kill the
 * process before its callback. Persist the session before commit and reconcile on re-entry.
 */
internal object IconUpdates {
    private const val TAG = "IconUpdates"
    private const val PREFIX = "com.oblatum.iconpack.ICON_RESULT."
    internal const val DEFAULT_AUTO_RESTORE = true
    private const val COMMIT_GRACE_MS = 12_000L
    private const val ASKED_FOREGROUND_GRACE_MS = 45_000L
    private const val ACTIVE_INSTALL_PROGRESS_THRESHOLD = 0.805f
    private const val SESSION_STALE_TIMEOUT_MS = 300_000L
    private const val SESSION_HARD_CAP_MS = 900_000L
    private const val BOOT_EPOCH_DRIFT_TOLERANCE_MS = 5_000L
    private val processToken: String = UUID.randomUUID().toString()
    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    val canRequestSilent = Build.VERSION.SDK_INT >= 31

    @Volatile
    private var hostActivityRef: WeakReference<Activity>? = null

    @Volatile
    private var hostResumedAtMonoMs: Long = 0L

    val visible: Boolean
        get() = hostActivityRef?.get()?.let { !it.isFinishing && !it.isDestroyed } == true

    fun attachHost(activity: Activity) {
        hostActivityRef = WeakReference(activity)
        hostResumedAtMonoMs = SystemClock.elapsedRealtime()
    }

    fun detachHost(activity: Activity) {
        if (hostActivityRef?.get() === activity) {
            hostActivityRef = null
            hostResumedAtMonoMs = 0L
        }
    }

    fun autoRestoreEnabled(c: Context): Boolean =
        prefs(c).getBoolean("autoRestore", DEFAULT_AUTO_RESTORE)

    fun usesFullInstall(): Boolean = requiresFullInstallSession(Build.MANUFACTURER, Build.BRAND)

    // The installer may finish in a different locale from the activity that displays the result.
    private enum class Outcome(@param:StringRes val text: Int) {
        APPLIED(R.string.icon_applied),
        SILENT(R.string.icon_applied_silent),
        CONTINUE(R.string.icon_continue),
        CANCELLED(R.string.icon_cancelled),
        INCOMPLETE(R.string.icon_incomplete),
        NOT_APPLIED(R.string.icon_not_applied),
        LEGACY(R.string.icon_legacy),
        INSTALLER_ERROR(R.string.icon_installer_error),
        ERROR(R.string.icon_update_error),
    }

    fun status(c: Context): String? {
        val p = prefs(c)
        val stored = p.getString("status", null) ?: return null
        // Older versions saved the full message.
        val outcome = Outcome.entries.firstOrNull { it.name == stored } ?: return stored
        return if (outcome == Outcome.INSTALLER_ERROR) c.getString(outcome.text, p.getInt("installerCode", 0))
        else c.getString(outcome.text)
    }

    fun hasSuccessStatus(c: Context): Boolean =
        when (prefs(c).getString("status", null)) {
            Outcome.APPLIED.name, Outcome.SILENT.name -> true
            else -> false
        }

    fun pendingRefreshSeq(c: Context): Long =
        prefs(c).getLong("pendingRefreshSeq", 0L)

    fun refreshAckSeq(c: Context): Long =
        prefs(c).getLong("refreshAckSeq", 0L)

    fun acknowledgeLauncherRefresh(c: Context, seq: Long) {
        if (seq <= 0L) return
        val p = prefs(c)
        if (p.getLong("refreshAckSeq", 0L) >= seq) return
        // Do not bump "revision" so acknowledging a local UI banner never fires stale
        // preference-change refreshes or clears unrelated status notices.
        check(p.edit().putLong("refreshAckSeq", seq).commit())
    }

    fun prefs(c: Context): SharedPreferences =
        c.getSharedPreferences("icon_install", Context.MODE_PRIVATE)

    fun allowed(c: Context): Boolean = Build.VERSION.SDK_INT < 26 ||
        c.packageManager.canRequestPackageInstalls()

    private fun boot(c: Context) =
        Settings.Global.getInt(c.contentResolver, Settings.Global.BOOT_COUNT, -1)

    private fun currentBootEpochMs(): Long =
        System.currentTimeMillis() - SystemClock.elapsedRealtime()

    private fun sameBoot(
        recordedBoot: Int,
        currentBoot: Int,
        recordedMono: Long,
        monoNow: Long,
        recordedProcess: String?,
        recordedBootEpoch: Long,
        currentBootEpoch: Long,
    ): Boolean {
        if (recordedMono !in 0L..monoNow) return false
        if (currentBoot >= 0) return recordedBoot == currentBoot
        if (recordedBoot != currentBoot) return false
        if (recordedProcess == processToken) return true
        return recordedBootEpoch != Long.MIN_VALUE &&
            abs(currentBootEpoch - recordedBootEpoch) <= BOOT_EPOCH_DRIFT_TOLERANCE_MS
    }

    fun waitMs(c: Context): Long {
        if (!canRequestSilent || usesFullInstall()) return 0
        val p = prefs(c)
        val uptime = SystemClock.uptimeMillis()
        val last = if (
            p.contains("silentAt") &&
            sameBoot(
                recordedBoot = p.getInt("boot", Int.MIN_VALUE),
                currentBoot = boot(c),
                recordedMono = p.getLong("silentAt", -1L),
                monoNow = uptime,
                recordedProcess = p.getString("bootProcess", null),
                recordedBootEpoch = p.getLong("bootEpoch", Long.MIN_VALUE),
                currentBootEpoch = currentBootEpochMs(),
            )
        ) {
            p.getLong("silentAt", 0L)
        } else {
            0L
        }
        return SplitPlan.remaining(uptime, last)
    }

    private fun SharedPreferences.Editor.save() {
        check(putLong("revision", System.nanoTime()).commit())
    }

    private fun clear(c: Context) = prefs(c).edit()
        .remove("session").remove("target").remove("queue").remove("restore")
        .remove("manual").remove("status").remove("installerCode")
        .remove("retrySystem").remove("queuedSystem").remove("targetSystem")
        .remove("asked").remove("askedAt").remove("askedAtMono").remove("askedBoot")
        .remove("askedProcess").remove("askedBootEpoch")
        .remove("when").remove("whenMono").remove("whenBoot").remove("whenProcess").remove("whenBootEpoch")
        .remove("idleAbandonTried").remove("missingSince").remove("missingBoot")
        .remove("missingProcess").remove("missingBootEpoch").remove("pendingRestore")
        .remove("pendingRefreshSeq")

    private fun stop(
        c: Context,
        outcome: Outcome,
        retry: String? = null,
        installerCode: Int? = null,
        keepPendingRestore: String? = null,
    ) {
        val edit = clear(c).putString("status", outcome.name)
        if (retry != null) edit.putString("retrySystem", retry)
        if (installerCode != null) edit.putInt("installerCode", installerCode)
        if (keepPendingRestore != null) edit.putString("pendingRestore", keepPendingRestore)
        edit.save()
    }

    fun pendingRestoreKey(c: Context): String? = pendingRestoreSystem(c)?.key

    fun pendingRestoreSystem(c: Context): IconSystem? {
        if (!consent(c) || !autoRestoreEnabled(c)) return null
        val p = prefs(c)
        if (p.contains("session") || p.contains("queuedSystem")) return null
        val pending = p.getString("pendingRestore", null) ?: return null
        if (pending == DEFAULT_SYSTEM) return null
        val now = runCatching { InstalledIcons(c) }.getOrNull() ?: return null
        if (p.getInt("restoreDismissedVersion", -1) == now.version) return null
        val target = now.byKey[pending] ?: return null
        if (target.profile == now.profile) {
            dispatch(c) { ctx ->
                prefs(ctx).edit().remove("pendingRestore").apply()
            }
            return null
        }
        return target
    }

    fun dismissPendingRestoreForCurrentVersion(c: Context) {
        dispatch(c) { ctx ->
            val version = runCatching { InstalledIcons(ctx).version }.getOrNull() ?: return@dispatch
            check(prefs(ctx).edit().putInt("restoreDismissedVersion", version).commit())
        }
    }

    fun dispatch(context: Context, done: () -> Unit = {}, action: (Context) -> Unit) {
        val c = context.applicationContext
        executor.execute {
            try {
                action(c)
            } catch (e: Exception) {
                Log.e(TAG, "Could not update icon resources", e)
                val p = prefs(c)
                val pending = p.getString("pendingRestore", null)
                    ?: if (p.getBoolean("restore", false)) {
                        p.getString("targetSystem", null) ?: p.getString("queuedSystem", null)
                    } else null
                stop(c, Outcome.ERROR, retry = pending, keepPendingRestore = pending)
            } finally {
                done()
            }
        }
    }

    fun reconcile(c: Context) {
        val p = prefs(c)
        if (!p.contains("version") && !p.contains("preferredSystem") && !p.contains("system")) return
        if (!consent(c)) {
            if (p.contains("queuedSystem")) cancel(c)
            return
        }
        val now = InstalledIcons(c)
        val previous = p.getInt("version", 0)
        if (previous != now.version) {
            IconUpdateJob.cancel(c)
            val legacy = p.getStringSet("choice", emptySet()).orEmpty()
            val choice = p.getString("preferredSystem", null)
                ?: p.getString("system", null)?.takeIf { it != DEFAULT_SYSTEM }
                ?: p.getString("retrySystem", null)
                ?: legacyChoice(legacy)
            val autoRestore = autoRestoreEnabled(c)
            val needsRestore = previous > 0 && previous < now.version &&
                choice != null && choice in now.byKey &&
                now.byKey.getValue(choice).profile != now.profile &&
                autoRestore
            // Always preserve preferredSystem across upgrades (never wipe it to "standard" when
            // the base APK upgrade resets active splits before restoration finishes).
            val edit = clear(c).remove("choice").putInt("version", now.version)
                .putString("system", now.current)
            if (choice != null && choice in now.byKey) {
                edit.putString("preferredSystem", choice)
            }
            if (needsRestore) {
                edit.putString("pendingRestore", choice)
                    .putString("retrySystem", choice)
                    .remove("restoreDismissedVersion")
            } else {
                edit.remove("pendingRestore")
            }
            if (legacy.isNotEmpty() && choice == null && autoRestore) {
                edit.putString("retrySystem", "miui").putString("status", Outcome.LEGACY.name)
            }
            edit.save()
            if (needsRestore) request(c, checkNotNull(choice), restore = true)
        } else if (p.contains("session")) {
            val id = p.getInt("session", -1)
            val target = p.getString("targetSystem", null)
            val installer = c.packageManager.packageInstaller
            val currentBoot = boot(c)
            val monoNow = SystemClock.elapsedRealtime()
            val bootEpochNow = currentBootEpochMs()
            val sessionAgeMs = sessionAgeMs(p, currentBoot, monoNow, bootEpochNow)
            val sessionInfo = installer.getSessionInfo(id)
            val sessionPresent = sessionInfo != null
            val asked = p.getBoolean("asked", false)
            val resumedAtMono = hostResumedAtMonoMs
            val askedAtMono = if (!asked) {
                0L
            } else {
                val storedAskedMono = p.getLong("askedAtMono", -1L)
                if (
                    sameBoot(
                        recordedBoot = p.getInt("askedBoot", Int.MIN_VALUE),
                        currentBoot = currentBoot,
                        recordedMono = storedAskedMono,
                        monoNow = monoNow,
                        recordedProcess = p.getString("askedProcess", null),
                        recordedBootEpoch = p.getLong("askedBootEpoch", Long.MIN_VALUE),
                        currentBootEpoch = bootEpochNow,
                    )
                ) {
                    storedAskedMono
                } else {
                    // Never fall back to 0L (which would immediately abandon a fresh prompt if the
                    // activity has been open longer than ASKED_FOREGROUND_GRACE_MS); anchor at monoNow.
                    p.edit()
                        .putInt("askedBoot", currentBoot)
                        .putLong("askedAtMono", monoNow)
                        .putString("askedProcess", processToken)
                        .putLong("askedBootEpoch", bootEpochNow)
                        .apply()
                    monoNow
                }
            }
            // Only count foreground idle time AFTER the user has returned to IconStylesActivity
            // (or after the prompt was fired if BAL silently kept us in foreground), so slow
            // user-confirmed installs after lingering on an OEM scan countdown are never aborted.
            val foregroundIdleOrigin = maxOf(resumedAtMono, askedAtMono)
            val foregroundIdleMs = if (asked && visible && resumedAtMono > 0L) {
                (monoNow - foregroundIdleOrigin).coerceAtLeast(0L)
            } else 0L
            when {
                target != null && now.byKey[target]?.profile == now.profile -> success(c, target)
                !sessionPresent -> {
                    // Measure COMMIT_GRACE_MS from when the session actually disappears (monotonic uptime)
                    // rather than when the confirmation dialog opened, so lingering >12s on HyperOS's
                    // security scan countdown never drops STATUS_SUCCESS or reports false NOT_APPLIED.
                    val storedMissing = p.getLong("missingSince", -1L)
                    val missingSince = if (
                        sameBoot(
                            recordedBoot = p.getInt("missingBoot", Int.MIN_VALUE),
                            currentBoot = currentBoot,
                            recordedMono = storedMissing,
                            monoNow = monoNow,
                            recordedProcess = p.getString("missingProcess", null),
                            recordedBootEpoch = p.getLong("missingBootEpoch", Long.MIN_VALUE),
                            currentBootEpoch = bootEpochNow,
                        )
                    ) {
                        storedMissing
                    } else {
                        p.edit()
                            .putInt("missingBoot", currentBoot)
                            .putLong("missingSince", monoNow)
                            .putString("missingProcess", processToken)
                            .putLong("missingBootEpoch", bootEpochNow)
                            .apply()
                        monoNow
                    }
                    if ((monoNow - missingSince).coerceAtLeast(0L) >= COMMIT_GRACE_MS ||
                        sessionAgeMs > SESSION_STALE_TIMEOUT_MS
                    ) {
                        val pending = if (p.getBoolean("restore", false)) target else null
                        stop(
                            c,
                            if (asked) Outcome.NOT_APPLIED else Outcome.INCOMPLETE,
                            retry = target,
                            keepPendingRestore = pending,
                        )
                    }
                }
                sessionAgeMs > SESSION_HARD_CAP_MS ||
                    (sessionAgeMs > SESSION_STALE_TIMEOUT_MS &&
                        sessionInfo.progress <= ACTIVE_INSTALL_PROGRESS_THRESHOLD) -> {
                    abandon(c, id)
                    val pending = if (p.getBoolean("restore", false)) target else null
                    stop(c, Outcome.INCOMPLETE, retry = target, keepPendingRestore = pending)
                }
                asked && visible && resumedAtMono > 0L &&
                    foregroundIdleMs >= ASKED_FOREGROUND_GRACE_MS &&
                    !p.getBoolean("idleAbandonTried", false) &&
                    sessionInfo.progress <= ACTIVE_INSTALL_PROGRESS_THRESHOLD -> {
                    // User returned to the foreground activity without confirming (or an OEM dialog
                    // dismissed silently without STATUS_FAILURE_ABORTED). Request a single abandon
                    // WITHOUT prematurely wiping "session":
                    // - If still awaiting confirmation (!mRelinquished), PackageInstaller destroys
                    //   the session and sends STATUS_FAILURE_ABORTED (or removes it -> !sessionPresent).
                    // - If the user DID confirm and PMS already took over (mRelinquished == true),
                    //   abandonSession() is a harmless no-op so the active install keeps running and
                    //   STATUS_SUCCESS is still delivered cleanly.
                    p.edit().putBoolean("idleAbandonTried", true).apply()
                    abandon(c, id)
                }
            }
        } else {
            runDue(c)
        }
    }

    fun setRestore(c: Context, enabled: Boolean) {
        val p = prefs(c)
        if (!enabled && p.getBoolean("restore", false) && p.contains("queuedSystem")) cancel(c)
        val edit = p.edit().putBoolean("autoRestore", enabled)
        if (!enabled) edit.remove("pendingRestore")
        edit.save()
    }

    fun cancel(c: Context) {
        if (!prefs(c).contains("queuedSystem")) return
        IconUpdateJob.cancel(c)
        stop(c, Outcome.CANCELLED)
    }

    fun runDue(c: Context) {
        val p = prefs(c)
        val target = p.getString("queuedSystem", null) ?: return
        if (waitMs(c) == 0L) request(c, target, p.getBoolean("restore", false))
    }

    fun consent(c: Context) =
        c.getSharedPreferences("privacy", Context.MODE_PRIVATE).getBoolean("agree", false)

    fun request(c: Context, target: String, restore: Boolean = false) {
        val p = prefs(c)
        if (!consent(c)) return
        if (restore && !autoRestoreEnabled(c)) return
        val now = InstalledIcons(c)

        // If an older session is already missing from PackageInstaller, clear it rather than
        // silently ignoring the user's explicit tap.
        if (p.contains("session")) {
            val existingId = p.getInt("session", -1)
            val existingAge = sessionAgeMs(p, boot(c), SystemClock.elapsedRealtime(), currentBootEpochMs())
            val existingInfo = c.packageManager.packageInstaller.getSessionInfo(existingId)
            val active = existingInfo != null
            val stillInFlight = active && (
                existingAge <= SESSION_STALE_TIMEOUT_MS ||
                    (existingAge <= SESSION_HARD_CAP_MS &&
                        existingInfo.progress > ACTIVE_INSTALL_PROGRESS_THRESHOLD)
                )
            if (stillInFlight) return
            abandon(c, existingId)
            clear(c).save()
        }

        if (restore && p.getInt("version", -1) != now.version) {
            return reconcile(c)
        }

        // For an explicit user switch, never drop the chosen target just because version changed,
        // and never overwrite preferredSystem before the new profile actually succeeds.
        val system = now.byKey[target] ?: return
        if (p.getInt("version", -1) != now.version) {
            p.edit().putInt("version", now.version).apply()
        }

        if (now.profile == system.profile) {
            IconUpdateJob.cancel(c)
            clear(c)
                .putInt("version", now.version)
                .putString("system", target)
                .putString("preferredSystem", target)
                .save()
            return
        }
        // On Xiaomi/HyperOS full-install devices, background upgrade restores cannot run silently
        // (and copying ~90 MB base.apk inside MY_PACKAGE_REPLACED risks a BroadcastReceiver ANR).
        // Record pendingRestore immediately so MainActivity offers one-tap foreground recovery.
        if (!allowed(c) || (restore && (!canRequestSilent || usesFullInstall()))) {
            stop(
                c,
                Outcome.CONTINUE,
                retry = target,
                keepPendingRestore = if (restore) target else null,
            )
            return
        }
        val delay = waitMs(c)
        if (delay > 0) {
            val edit = clear(c)
                .putInt("version", now.version)
                .putString("queuedSystem", target)
                .putBoolean("restore", restore)
            if (restore) edit.putString("pendingRestore", target)
            edit.save()
            IconUpdateJob.schedule(c, delay)
            return
        }
        install(c, now.plan(target), system.profile, target, restore)
    }

    private fun install(
        c: Context,
        plan: SplitPlan,
        targetProfile: String,
        target: String,
        restore: Boolean
    ) {
        val installer = c.packageManager.packageInstaller
        val mode = if (plan.fullInstall) {
            PackageInstaller.SessionParams.MODE_FULL_INSTALL
        } else {
            PackageInstaller.SessionParams.MODE_INHERIT_EXISTING
        }
        val includeSplit = !plan.fullInstall || targetProfile != DEFAULT_SYSTEM
        val splitBytes = if (includeSplit) {
            c.assets.open("variants/${plan.write}").use { it.readBytes() }
        } else {
            null
        }

        val preservedApks = if (plan.fullInstall) collectBaseAndExternalSplits(c) else emptyList()
        val totalSize = preservedApks.sumOf { it.second.length() } + (splitBytes?.size?.toLong() ?: 0L)

        val params = PackageInstaller.SessionParams(mode)
        params.setAppPackageName(c.packageName)
        if (totalSize > 0L) params.setSize(totalSize)
        if (Build.VERSION.SDK_INT >= 31) {
            // Full-install devices (Xiaomi / HyperOS) reject silent third-party self-updates with
            // STATUS_FAILURE_ABORTED before the 30 s SilentUpdatePolicy throttle kicks in on the
            // second tap; request user confirmation explicitly on the first tap.
            params.setRequireUserAction(
                if (requiresExplicitUserAction(plan)) {
                    PackageInstaller.SessionParams.USER_ACTION_REQUIRED
                } else {
                    PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED
                },
            )
        }
        if (!plan.fullInstall && Build.VERSION.SDK_INT >= 34 && plan.addingOnly) {
            params.setDontKillApp(true)
        }

        val id = installer.createSession(params)
        try {
            installer.openSession(id).use { session ->
                if (plan.fullInstall) {
                    // HyperOS / MIUI PackageInstaller parses base.apk in the session staging directory;
                    // a split-only MODE_INHERIT_EXISTING session yields PackageInfo == null (error 33).
                    for ((entryName, apkFile) in preservedApks) {
                        apkFile.inputStream().use { source ->
                            session.openWrite(entryName, 0, apkFile.length()).use { stream ->
                                source.copyTo(stream)
                                session.fsync(stream)
                            }
                        }
                    }
                } else {
                    plan.remove.forEach(session::removeSplit)
                }
                if (splitBytes != null) {
                    session.openWrite(plan.write, 0, splitBytes.size.toLong()).use { stream ->
                        stream.write(splitBytes)
                        session.fsync(stream)
                    }
                }
                val result = Intent(c, IconInstallReceiver::class.java).setAction(PREFIX + id)
                val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                    (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
                val callback = PendingIntent.getBroadcast(c, id, result, flags)
                val commitWall = System.currentTimeMillis()
                val commitMono = SystemClock.elapsedRealtime()
                clear(c).putInt("session", id).putString("targetSystem", target)
                    .putBoolean("restore", restore).putBoolean("asked", false)
                    .putLong("when", commitWall)
                    .putLong("whenMono", commitMono)
                    .putInt("whenBoot", boot(c))
                    .putString("whenProcess", processToken)
                    .putLong("whenBootEpoch", commitWall - commitMono).save()
                session.commit(callback.intentSender)
            }
        } catch (e: Exception) {
            abandon(c, id)
            throw e
        }
    }

    private fun collectBaseAndExternalSplits(c: Context): List<Pair<String, File>> {
        val pkgInfo = runCatching { c.packageManager.getPackageInfo(c.packageName, 0) }.getOrNull()
        val appInfo = pkgInfo?.applicationInfo ?: c.applicationInfo
        val base = File(appInfo.sourceDir)
        val result = mutableListOf("base.apk" to base)
        val names = pkgInfo?.splitNames.orEmpty()
        val dirs = appInfo.splitSourceDirs.orEmpty()
        for (i in 0 until minOf(names.size, dirs.size)) {
            val splitName = names[i]
            if (splitName.startsWith("config.ob_system.")) continue
            val file = File(dirs[i])
            if (file.isFile) result.add("$splitName.apk" to file)
        }
        return result
    }

    private fun sessionAgeMs(
        p: SharedPreferences,
        currentBoot: Int,
        monoNow: Long,
        currentBootEpoch: Long,
    ): Long {
        val storedWhenMono = p.getLong("whenMono", -1L)
        return if (
            sameBoot(
                recordedBoot = p.getInt("whenBoot", Int.MIN_VALUE),
                currentBoot = currentBoot,
                recordedMono = storedWhenMono,
                monoNow = monoNow,
                recordedProcess = p.getString("whenProcess", null),
                recordedBootEpoch = p.getLong("whenBootEpoch", Long.MIN_VALUE),
                currentBootEpoch = currentBootEpoch,
            )
        ) {
            (monoNow - storedWhenMono).coerceAtLeast(0L)
        } else {
            (System.currentTimeMillis() - p.getLong("when", 0L)).coerceAtLeast(0L)
        }
    }

    private fun abandon(c: Context, id: Int) {
        runCatching { c.packageManager.packageInstaller.abandonSession(id) }
    }

    private fun success(c: Context, applied: String) {
        val p = prefs(c)
        val silent = canRequestSilent && !p.getBoolean("asked", false)
        val nextRefreshSeq = p.getLong("appliedSeqCounter", 0L) + 1L
        val edit = clear(c)
            .putString("system", applied)
            .putString("preferredSystem", applied)
            .remove("pendingRestore")
            .remove("restoreDismissedVersion")
            .putString("status", (if (silent) Outcome.SILENT else Outcome.APPLIED).name)
            .putLong("appliedSeqCounter", nextRefreshSeq)
            .putLong("pendingRefreshSeq", nextRefreshSeq)
        if (silent) {
            edit.putLong("silentAt", SystemClock.uptimeMillis())
                .putInt("boot", boot(c))
                .putString("bootProcess", processToken)
                .putLong("bootEpoch", currentBootEpochMs())
        }
        edit.save()
    }

    fun result(c: Context, intent: Intent) {
        val p = prefs(c)
        val id = intent.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, -1)
        if (id < 0 || id != p.getInt("session", -1) || intent.action != PREFIX + id) return
        val target = p.getString("targetSystem", null) ?: return
        val isRestore = p.getBoolean("restore", false)
        when (val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                // Never pop an installer over another app for a background upgrade restore;
                // preserve pendingRestore so MainActivity offers one-tap recovery on next open.
                if (!visible || isRestore) {
                    stop(
                        c,
                        Outcome.CONTINUE,
                        retry = target,
                        keepPendingRestore = if (isRestore) target else null,
                    )
                    abandon(c, id)
                    return
                }
                @Suppress("DEPRECATION")
                val confirmIntent = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
                if (confirmIntent == null) {
                    Log.w(TAG, "Missing confirmation intent for installer session $id")
                    abandon(c, id)
                    stop(
                        c,
                        Outcome.CONTINUE,
                        retry = target,
                        keepPendingRestore = if (isRestore) target else null,
                    )
                    return
                }
                val askedWall = System.currentTimeMillis()
                val askedMono = SystemClock.elapsedRealtime()
                p.edit()
                    .putBoolean("asked", true)
                    .putLong("askedAt", askedWall)
                    .putLong("askedAtMono", askedMono)
                    .putInt("askedBoot", boot(c))
                    .putString("askedProcess", processToken)
                    .putLong("askedBootEpoch", askedWall - askedMono)
                    .save()
                // Launch strictly from the resumed foreground Activity on the main thread so
                // Android 14–17 BAL never silently drops a background startActivity() call.
                val initialHost = hostActivityRef?.get()?.takeIf { !it.isFinishing && !it.isDestroyed }
                if (initialHost != null) {
                    mainHandler.post {
                        val activeHost = hostActivityRef?.get()
                            ?.takeIf { !it.isFinishing && !it.isDestroyed }
                        if (activeHost == null) {
                            dispatch(c) {
                                if (prefs(it).getInt("session", -1) == id) {
                                    abandon(it, id)
                                    stop(it, Outcome.CONTINUE, retry = target)
                                }
                            }
                            return@post
                        }
                        try {
                            activeHost.startActivity(confirmIntent)
                        } catch (e: RuntimeException) {
                            Log.e(TAG, "Foreground confirm launch failed", e)
                            dispatch(c) {
                                if (prefs(it).getInt("session", -1) == id) {
                                    abandon(it, id)
                                    stop(it, Outcome.CONTINUE, retry = target)
                                }
                            }
                        }
                    }
                } else {
                    abandon(c, id)
                    stop(c, Outcome.CONTINUE, retry = target)
                }
            }
            PackageInstaller.STATUS_SUCCESS -> {
                val now = InstalledIcons(c)
                if (now.byKey[target]?.profile == now.profile) success(c, target)
                else stop(c, Outcome.INCOMPLETE, retry = target, keepPendingRestore = if (isRestore) target else null)
            }
            PackageInstaller.STATUS_FAILURE_ABORTED -> {
                val msg = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
                val legacy = intent.getIntExtra("android.content.pm.extra.LEGACY_STATUS", 0)
                Log.w(TAG, "Install session $id aborted (legacy=$legacy, asked=${p.getBoolean("asked", false)}): $msg")
                stop(c, Outcome.CANCELLED, retry = target, keepPendingRestore = if (isRestore) target else null)
            }
            else -> {
                val msg = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
                val legacy = intent.getIntExtra("android.content.pm.extra.LEGACY_STATUS", 0)
                Log.w(TAG, "Install session $id failed (status=$status, legacy=$legacy): $msg")
                stop(
                    c,
                    Outcome.INSTALLER_ERROR,
                    retry = target,
                    installerCode = status,
                    keepPendingRestore = if (isRestore) target else null,
                )
            }
        }
    }
}

internal fun requiresFullInstallSession(manufacturer: String, brand: String): Boolean {
    val brands = setOf("xiaomi", "redmi", "poco")
    return manufacturer.trim().lowercase() in brands || brand.trim().lowercase() in brands
}

internal fun requiresExplicitUserAction(plan: SplitPlan): Boolean = plan.fullInstall

class IconInstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        IconUpdates.dispatch(context, pending::finish) { c ->
            if (intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) IconUpdates.reconcile(c)
            else IconUpdates.result(c, intent)
        }
    }
}
