package com.oblatum.iconpack.variants

import org.junit.Assert.*
import org.junit.Test

class SplitPlanTest {
    private val systems = setOf("standard", "miui", "smartisan", "oneplus")
    private fun layer(n: Int) = "config.ob_system.l$n"

    @Test fun anySystemChangeWritesExactlyOneCompleteProfile() {
        for (sdk in listOf(23, 30, 31, 33, 34, 36, 37)) {
            var installed = setOf("config.en")
            for (i in 0 until 32) {
                val next = systems.elementAt((i + 1) % systems.size)
                val plan = SplitPlan.create(systems, next, installed, 6, sdk)
                val depth = if (sdk < 34) 1 else i % 6 + 1
                assertEquals("ob_system.l$depth.$next.apk", plan.write)
                assertEquals(sdk >= 34 && (i == 0 || depth != 1), plan.addingOnly)
                installed = installed.minus(plan.remove.toSet()) + layer(depth)
                assertEquals((1..depth).map { layer(it) }.toSet() + "config.en", installed)
            }
        }
    }

    @Test fun brokenChainRecyclesOnlyOurOwnLayers() {
        val installed = setOf(layer(1), layer(3), layer(5), "config.en")
        val plan = SplitPlan.create(systems, "standard", installed, 6, 34)
        assertFalse(plan.addingOnly)
        assertEquals(listOf(layer(3), layer(5)), plan.remove)
        assertEquals("ob_system.l1.standard.apk", plan.write)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectUnknownSystem() {
        SplitPlan.create(systems, "../other", emptySet(), 6, 36)
    }

    @Test fun accountForUptimeAndReboot() {
        assertEquals(30_000L, SplitPlan.remaining(52_000L, 50_000L))
        assertEquals(0L, SplitPlan.remaining(82_000L, 50_000L))
        assertEquals(31_000L, SplitPlan.remaining(1_000L, 50_000L))
    }

    @Test fun fullInstallModeAlwaysTargetsLayerOneWithoutDontKill() {
        val installed = setOf(layer(1), layer(2), "config.en")
        val plan = SplitPlan.create(systems, "miui", installed, 6, 37, fullInstall = true)
        assertTrue(plan.fullInstall)
        assertTrue(requiresExplicitUserAction(plan))
        assertFalse(plan.addingOnly)
        assertTrue(plan.remove.isEmpty())
        assertEquals("ob_system.l1.miui.apk", plan.write)
        assertFalse(requiresExplicitUserAction(SplitPlan.create(systems, "miui", installed, 6, 37, fullInstall = false)))
        assertTrue(requiresFullInstallSession("Xiaomi", "Redmi"))
        assertTrue(requiresFullInstallSession("XIAOMI", "POCO"))
        assertFalse(requiresFullInstallSession("Google", "google"))
    }
}
