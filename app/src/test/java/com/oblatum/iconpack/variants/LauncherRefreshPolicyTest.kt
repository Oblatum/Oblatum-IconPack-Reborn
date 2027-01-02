package com.oblatum.iconpack.variants

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherRefreshPolicyTest {

    @Test
    fun detectsColorOsFamilyOnlyForOplusDefaultLaunchers() {
        assertEquals(
            LauncherRefreshFamily.COLOROS,
            LauncherRefreshPolicy.detectFamily(
                defaultHomePackage = "com.android.launcher",
                installedPackages = setOf(LauncherRefreshPolicy.COLOROS_UXDESIGN_PACKAGE),
                manufacturer = "OPPO",
                brand = "OPPO",
            ),
        )
        assertEquals(
            LauncherRefreshFamily.COLOROS,
            LauncherRefreshPolicy.detectFamily(
                defaultHomePackage = " com.android.launcher ",
                installedPackages = setOf(LauncherRefreshPolicy.COLOROS_UXDESIGN_PACKAGE),
                manufacturer = "OnePlus",
                brand = "OnePlus",
            ),
        )
        assertEquals(
            LauncherRefreshFamily.COLOROS,
            LauncherRefreshPolicy.detectFamily(
                defaultHomePackage = "com.android.launcher",
                installedPackages = emptySet(),
                manufacturer = "realme",
                brand = "realme",
            ),
        )
        for (explicitHome in listOf("com.oppo.launcher", "com.oplus.launcher")) {
            assertEquals(
                LauncherRefreshFamily.COLOROS,
                LauncherRefreshPolicy.detectFamily(
                    defaultHomePackage = explicitHome,
                    installedPackages = setOf(LauncherRefreshPolicy.GIP_PACKAGE),
                    manufacturer = "OPPO",
                    brand = "OPPO",
                ),
            )
        }
    }

    @Test
    fun detectsOriginOsFamilyOnlyForVivoDefaultLauncher() {
        assertEquals(
            LauncherRefreshFamily.ORIGINOS,
            LauncherRefreshPolicy.detectFamily(
                defaultHomePackage = "com.bbk.launcher2",
                installedPackages = setOf(LauncherRefreshPolicy.GIP_PACKAGE),
                manufacturer = "vivo",
                brand = "iQOO",
            ),
        )
    }

    @Test
    fun detectsXiaomiHyperOsHelperPriorityAndFallback() {
        assertEquals(
            LauncherRefreshFamily.HYPERCHANGER,
            LauncherRefreshPolicy.detectFamily(
                defaultHomePackage = "com.miui.home",
                installedPackages = setOf(
                    LauncherRefreshPolicy.HYPERCHANGER_PACKAGE,
                    LauncherRefreshPolicy.GIP_PACKAGE,
                ),
                manufacturer = "Xiaomi",
                brand = "Redmi",
            ),
        )
        assertEquals(
            LauncherRefreshFamily.GIP,
            LauncherRefreshPolicy.detectFamily(
                defaultHomePackage = "com.miui.home",
                installedPackages = setOf(LauncherRefreshPolicy.GIP_PACKAGE),
                manufacturer = "Xiaomi",
                brand = "Xiaomi",
            ),
        )
        assertEquals(
            LauncherRefreshFamily.HYPEROS,
            LauncherRefreshPolicy.detectFamily(
                defaultHomePackage = "com.miui.home",
                installedPackages = emptySet(),
                manufacturer = "Xiaomi",
                brand = "POCO",
            ),
        )
    }

    @Test
    fun detectsGipOnOtherStockLaunchersAndNeverMisusesHyperChangerOffXiaomi() {
        val gipAndHyperChanger = setOf(
            LauncherRefreshPolicy.GIP_PACKAGE,
            LauncherRefreshPolicy.HYPERCHANGER_PACKAGE,
        )
        val stockHomes = listOf(
            "com.google.android.apps.nexuslauncher",
            "com.sec.android.app.launcher",
            "com.huawei.android.launcher",
            "com.hihonor.android.launcher",
            "com.android.launcher3",
            "com.sonymobile.home",
        )
        for (home in stockHomes) {
            assertEquals(
                LauncherRefreshFamily.GIP,
                LauncherRefreshPolicy.detectFamily(home, gipAndHyperChanger, "Generic", "Generic"),
            )
            assertEquals(
                LauncherRefreshFamily.NONE,
                LauncherRefreshPolicy.detectFamily(
                    home,
                    setOf(LauncherRefreshPolicy.HYPERCHANGER_PACKAGE),
                    "Generic",
                    "Generic",
                ),
            )
        }
    }

    @Test
    fun neverMisclassifiesThirdPartyOrUnsetLaunchersEvenWithHelpersInstalled() {
        val allHelpers = setOf(
            LauncherRefreshPolicy.COLOROS_UXDESIGN_PACKAGE,
            LauncherRefreshPolicy.HYPERCHANGER_PACKAGE,
            LauncherRefreshPolicy.GIP_PACKAGE,
        )
        for (thirdParty in listOf("com.teslacoilsw.launcher", "app.lawnchair", "bitpit.launcher", "com.microsoft.launcher")) {
            assertEquals(
                LauncherRefreshFamily.NONE,
                LauncherRefreshPolicy.detectFamily(thirdParty, allHelpers, "OPPO", "OnePlus"),
            )
            assertEquals(
                LauncherRefreshFamily.NONE,
                LauncherRefreshPolicy.detectFamily(thirdParty, allHelpers, "vivo", "vivo"),
            )
            assertEquals(
                LauncherRefreshFamily.NONE,
                LauncherRefreshPolicy.detectFamily(thirdParty, allHelpers, "Xiaomi", "Redmi"),
            )
        }
        for (emptyHome in listOf(null, "", "   ", "android")) {
            assertEquals(
                LauncherRefreshFamily.NONE,
                LauncherRefreshPolicy.detectFamily(emptyHome, allHelpers, "Xiaomi", "Xiaomi"),
            )
        }
        assertEquals(
            LauncherRefreshFamily.NONE,
            LauncherRefreshPolicy.detectFamily("com.android.launcher", emptySet(), "Meizu", "Meizu"),
        )
    }

    @Test
    fun candidateTargetsPreferActionQualifiedAndExcludePrivilegedActions() {
        val coloros = LauncherRefreshPolicy.candidateTargets(LauncherRefreshFamily.COLOROS)
        assertTrue(coloros.isNotEmpty())
        assertEquals("com.oplus.uxdesign.icon.ACTION_UX_GUIDE_ACTIVITY", coloros.first().action)
        assertNull(coloros.last().action)
        assertTrue(coloros.none { it.action == "com.oplus.uxdesign.personal.ACTION_LAUNCH_PERSONAL" })
        assertTrue(coloros.all { it.newTask })

        val originos = LauncherRefreshPolicy.candidateTargets(LauncherRefreshFamily.ORIGINOS)
        assertTrue(originos.isNotEmpty())
        assertTrue(originos.all { !it.action.isNullOrBlank() && it.newTask })
        val themeStyle = originos.first { it.id == "originos_theme_icon_style" }
        assertEquals("com.bbk.launcher2.setting_theme_icon_style", themeStyle.action)
        assertEquals("com.bbk.launcher2.settings.ThemeIconStyleSetting", themeStyle.className)

        val hyperChanger = LauncherRefreshPolicy.candidateTargets(LauncherRefreshFamily.HYPERCHANGER)
        assertEquals(3, hyperChanger.size)
        assertEquals("btm.m.os4.systemuihook.APPLY_ICON_PACK", hyperChanger.first().action)
        assertTrue(hyperChanger.all { it.includePackageExtra && it.newTask })
        assertEquals("DESKTOP_CUSTOM_ICON_PACKS", hyperChanger.first().extras["target_page"])
        assertEquals("android.intent.category.LAUNCHER", hyperChanger[1].category)
        assertEquals("de.robv.android.xposed.category.MODULE_SETTINGS", hyperChanger[2].category)

        val gip = LauncherRefreshPolicy.candidateTargets(LauncherRefreshFamily.GIP)
        assertEquals(2, gip.size)
        assertEquals("com.richardluo.globalIconPack.APPLY_ICON_PACK", gip.first().action)
        assertTrue(gip.all { it.includePackageExtra && it.newTask })

        assertTrue(LauncherRefreshPolicy.candidateTargets(LauncherRefreshFamily.HYPEROS).isEmpty())
        assertTrue(LauncherRefreshPolicy.candidateTargets(LauncherRefreshFamily.NONE).isEmpty())
    }

    @Test
    fun candidateSelectionEnforcesSaferIntentsPackageOwnershipPermissionsAndEnabledState() {
        val nullActionFallback = LauncherRefreshPolicy.candidateTargets(LauncherRefreshFamily.COLOROS)
            .first { it.id == "coloros_ux_component_fallback" }
        val uxCandidate = ResolvedActivityCandidate(
            packageName = LauncherRefreshPolicy.COLOROS_UXDESIGN_PACKAGE,
            className = "com.oplus.uxdesign.icon.UxIconStyleActivity",
            exported = true,
            permission = null,
            appEnabled = true,
            componentEnabled = true,
        )
        // Android 15+ blocks null-action cross-app component launches
        assertFalse(LauncherRefreshPolicy.isTargetAllowedOnSdk(nullActionFallback, sdkInt = 35))
        assertNull(LauncherRefreshPolicy.selectFirstValidCandidate(nullActionFallback, listOf(uxCandidate), sdkInt = 37))
        assertEquals(
            uxCandidate,
            LauncherRefreshPolicy.selectFirstValidCandidate(nullActionFallback, listOf(uxCandidate), sdkInt = 34),
        )

        // Rejects system ResolverActivity, protected permission, non-exported, or disabled states
        val gipLaunch = LauncherRefreshPolicy.candidateTargets(LauncherRefreshFamily.GIP)
            .first { it.id == "gip_launch" }
        val resolverActivity = ResolvedActivityCandidate(
            packageName = "android",
            className = "com.android.internal.app.ResolverActivity",
            exported = true,
            permission = null,
            appEnabled = true,
            componentEnabled = true,
        )
        val guarded = ResolvedActivityCandidate(
            packageName = LauncherRefreshPolicy.GIP_PACKAGE,
            className = "com.richardluo.globalIconPack.ui.PrivateActivity",
            exported = true,
            permission = "com.example.SAFE",
            appEnabled = true,
            componentEnabled = true,
        )
        val disabledComp = ResolvedActivityCandidate(
            packageName = LauncherRefreshPolicy.GIP_PACKAGE,
            className = "com.richardluo.globalIconPack.ui.HiddenLauncher",
            exported = true,
            permission = null,
            appEnabled = true,
            componentEnabled = false,
        )
        val validGip = ResolvedActivityCandidate(
            packageName = LauncherRefreshPolicy.GIP_PACKAGE,
            className = "com.richardluo.globalIconPack.ui.MainActivity",
            exported = true,
            permission = null,
            appEnabled = true,
            componentEnabled = true,
        )
        assertEquals(
            validGip,
            LauncherRefreshPolicy.selectFirstValidCandidate(
                gipLaunch,
                listOf(resolverActivity, guarded, disabledComp, validGip),
                sdkInt = 37,
            ),
        )
        assertNull(
            LauncherRefreshPolicy.selectFirstValidCandidate(
                gipLaunch,
                listOf(resolverActivity, validGip.copy(appEnabled = false), validGip.copy(exported = false)),
                sdkInt = 37,
            ),
        )

        // Explicit className spec rejects a different class matched by the same action
        val hcApply = LauncherRefreshPolicy.candidateTargets(LauncherRefreshFamily.HYPERCHANGER)
            .first { it.id == "hyperchanger_apply" }
        val otherClass = ResolvedActivityCandidate(
            packageName = LauncherRefreshPolicy.HYPERCHANGER_PACKAGE,
            className = "btm.m.os4.systemuihook.OtherActivity",
            exported = true,
            permission = null,
            appEnabled = true,
            componentEnabled = true,
        )
        assertNull(LauncherRefreshPolicy.selectFirstValidCandidate(hcApply, listOf(otherClass), sdkInt = 37))
    }

    @Test
    fun relayGateHandlesSuccessLegacyDismissChangeAndFailureCleanly() {
        assertTrue(
            LauncherRefreshPolicy.shouldShowRefreshRelay(
                family = LauncherRefreshFamily.HYPERCHANGER,
                busy = false,
                queued = false,
                selectionChanged = false,
                pendingRefreshSeq = 2L,
                refreshAckSeq = 1L,
                hasSuccessStatus = true,
            ),
        )
        assertTrue(
            LauncherRefreshPolicy.shouldShowRefreshRelay(
                family = LauncherRefreshFamily.HYPEROS,
                busy = false,
                queued = false,
                selectionChanged = false,
                pendingRefreshSeq = 1L,
                refreshAckSeq = 0L,
                hasSuccessStatus = true,
            ),
        )
        // Legacy status before pendingRefreshSeq existed (seq == 0) must not pop stale card
        assertFalse(
            LauncherRefreshPolicy.shouldShowRefreshRelay(
                family = LauncherRefreshFamily.COLOROS,
                busy = false,
                queued = false,
                selectionChanged = false,
                pendingRefreshSeq = 0L,
                refreshAckSeq = 0L,
                hasSuccessStatus = true,
            ),
        )
        // Dismissed / acknowledged or ack ahead of pending
        assertFalse(
            LauncherRefreshPolicy.shouldShowRefreshRelay(
                family = LauncherRefreshFamily.COLOROS,
                busy = false,
                queued = false,
                selectionChanged = false,
                pendingRefreshSeq = 2L,
                refreshAckSeq = 2L,
                hasSuccessStatus = true,
            ),
        )
        assertFalse(
            LauncherRefreshPolicy.shouldShowRefreshRelay(
                family = LauncherRefreshFamily.COLOROS,
                busy = false,
                queued = false,
                selectionChanged = false,
                pendingRefreshSeq = 1L,
                refreshAckSeq = 3L,
                hasSuccessStatus = true,
            ),
        )
        // User selected another style card -> relay yields to Apply button
        assertFalse(
            LauncherRefreshPolicy.shouldShowRefreshRelay(
                family = LauncherRefreshFamily.ORIGINOS,
                busy = false,
                queued = false,
                selectionChanged = true,
                pendingRefreshSeq = 2L,
                refreshAckSeq = 1L,
                hasSuccessStatus = true,
            ),
        )
        // Non-success status (cancelled / failed) or standard launcher
        assertFalse(
            LauncherRefreshPolicy.shouldShowRefreshRelay(
                family = LauncherRefreshFamily.ORIGINOS,
                busy = false,
                queued = false,
                selectionChanged = false,
                pendingRefreshSeq = 2L,
                refreshAckSeq = 1L,
                hasSuccessStatus = false,
            ),
        )
        assertFalse(
            LauncherRefreshPolicy.shouldShowRefreshRelay(
                family = LauncherRefreshFamily.NONE,
                busy = false,
                queued = false,
                selectionChanged = false,
                pendingRefreshSeq = 2L,
                refreshAckSeq = 0L,
                hasSuccessStatus = true,
            ),
        )
        // Busy or queued
        assertFalse(
            LauncherRefreshPolicy.shouldShowRefreshRelay(
                family = LauncherRefreshFamily.GIP,
                busy = true,
                queued = false,
                selectionChanged = false,
                pendingRefreshSeq = 2L,
                refreshAckSeq = 0L,
                hasSuccessStatus = true,
            ),
        )
        assertFalse(
            LauncherRefreshPolicy.shouldShowRefreshRelay(
                family = LauncherRefreshFamily.GIP,
                busy = false,
                queued = true,
                selectionChanged = false,
                pendingRefreshSeq = 2L,
                refreshAckSeq = 0L,
                hasSuccessStatus = true,
            ),
        )
    }

    @Test
    fun formatsActiveSplitLayersCompactly() {
        assertNull(LauncherRefreshPolicy.formatActiveSplitLayers(emptyList()))
        assertNull(
            LauncherRefreshPolicy.formatActiveSplitLayers(
                listOf("config.en", "config.ob_system.l", "config.ob_system.labc"),
            ),
        )
        assertEquals("l1", LauncherRefreshPolicy.formatActiveSplitLayers(listOf("config.ob_system.l1")))
        assertEquals(
            "l1..l2",
            LauncherRefreshPolicy.formatActiveSplitLayers(
                listOf("config.ob_system.l2", "config.ob_system.l1", "config.ob_system.l1"),
            ),
        )
        assertEquals(
            "l2..l3",
            LauncherRefreshPolicy.formatActiveSplitLayers(
                listOf("config.ob_system.l3", "config.ob_system.l2"),
            ),
        )
        assertEquals(
            "l1,l3,l5",
            LauncherRefreshPolicy.formatActiveSplitLayers(
                listOf("config.ob_system.l5", "config.ob_system.l1", "config.ob_system.l3"),
            ),
        )
    }
}
