package com.oblatum.iconpack.variants

/**
 * All aliases change atomically. Each layer describes the whole system and
 * explicitly restores every override belonging to another system.
 */
internal data class SplitPlan(
    val write: String,
    val remove: List<String>,
    val addingOnly: Boolean,
    val fullInstall: Boolean = false
) {
    companion object {
        private const val PREFIX = "config.ob_system.l"

        fun create(
            systems: Set<String>, target: String, installed: Set<String>, layers: Int, sdk: Int,
            fullInstall: Boolean = false
        ): SplitPlan {
            require(target in systems && target.matches(Regex("[a-z][a-z0-9_]*")))
            require(layers > 0)
            if (fullInstall) {
                return SplitPlan("ob_system.l1.$target.apk", emptyList(), addingOnly = false, fullInstall = true)
            }
            val active = (1..layers).filter { "$PREFIX$it" in installed }
            val top = active.lastOrNull() ?: 0
            val append = sdk >= 34 && active.size == top && top < layers
            val next = if (append) top + 1 else 1
            val remove = if (append) emptyList() else active.filter { it > 1 }.map { "$PREFIX$it" }
            return SplitPlan("ob_system.l$next.$target.apk", remove, append, fullInstall = false)
        }

        /** Android throttles silent updates using uptime, which resets at boot. */
        fun remaining(now: Long, last: Long): Long {
            val previous = if (last in 0..now) last else 0
            return (32_000L - (now - previous)).coerceAtLeast(0)
        }
    }
}
