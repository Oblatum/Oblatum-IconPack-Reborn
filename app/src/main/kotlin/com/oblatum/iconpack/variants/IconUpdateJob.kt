package com.oblatum.iconpack.variants

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.util.Log

/** A single, replaceable job. The foreground countdown calls the same serialized queue. */
class IconUpdateJob : JobService() {
    companion object {
        private const val TAG = "IconUpdateJob"
        private const val ID = 0x4f424c

        fun schedule(c: Context, delay: Long): Boolean {
            val scheduler = c.getSystemService(JobScheduler::class.java)
            if (scheduler == null) {
                Log.w(TAG, "JobScheduler unavailable; skipping delayed icon update")
                return false
            }
            val job = JobInfo.Builder(ID, ComponentName(c, IconUpdateJob::class.java))
                .setMinimumLatency(delay)
                .setOverrideDeadline(delay + 5_000L)
                .build()
            val ok = runCatching { scheduler.schedule(job) == JobScheduler.RESULT_SUCCESS }
                .getOrDefault(false)
            if (!ok) Log.w(TAG, "Failed to schedule delayed icon update (delay=${delay}ms)")
            return ok
        }

        fun cancel(c: Context) = c.getSystemService(JobScheduler::class.java)?.cancel(ID)
    }

    override fun onStartJob(params: JobParameters): Boolean {
        IconUpdates.dispatch(this, done = {
            jobFinished(params, false)
            // Scheduler latency includes deep sleep, the silent interval uses uptime.
            if (IconUpdates.prefs(this).contains("queuedSystem")) {
                schedule(this, IconUpdates.waitMs(this).coerceAtLeast(1000L))
            }
        }) { c -> IconUpdates.reconcile(c) }
        return true
    }

    override fun onStopJob(params: JobParameters) = IconUpdates.prefs(this).contains("queuedSystem")
}
