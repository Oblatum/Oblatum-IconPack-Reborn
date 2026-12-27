package com.oblatum.iconpack

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChangelogAutoShowTest {

    @Test
    fun freshInstall_doesNotShowChangelogAndRecordsBaseline() {
        val decision = evaluateAutoShowChangelog(
            savedVersionCode = -1L,
            savedChangelogTitle = null,
            currentVersionCode = 316L,
            latestChangelogTitle = "v4.0.0-beta1",
            hasPriorUserInstall = false,
            hasPrivacyConsent = false,
            hasChangelogContent = true,
        )
        assertFalse(decision.shouldShowChangelog)
        assertEquals(316L, decision.versionCodeToRecord)
        assertEquals("v4.0.0-beta1", decision.changelogTitleToRecord)
    }

    @Test
    fun legacyUpgrade_fromPreTrackingRelease_showsChangelogOnce() {
        val decision = evaluateAutoShowChangelog(
            savedVersionCode = -1L,
            savedChangelogTitle = null,
            currentVersionCode = 316L,
            latestChangelogTitle = "v4.0.0-beta1",
            hasPriorUserInstall = true,
            hasPrivacyConsent = true,
            hasChangelogContent = true,
        )
        assertTrue(decision.shouldShowChangelog)
        assertEquals(316L, decision.versionCodeToRecord)
        assertEquals("v4.0.0-beta1", decision.changelogTitleToRecord)
    }

    @Test
    fun versionCodeUpgrade_showsChangelogAndUpdatesBaseline() {
        val decision = evaluateAutoShowChangelog(
            savedVersionCode = 316L,
            savedChangelogTitle = "v4.0.0-beta1",
            currentVersionCode = 317L,
            latestChangelogTitle = "v4.0.0-beta2",
            hasPriorUserInstall = true,
            hasPrivacyConsent = true,
            hasChangelogContent = true,
        )
        assertTrue(decision.shouldShowChangelog)
        assertEquals(317L, decision.versionCodeToRecord)
        assertEquals("v4.0.0-beta2", decision.changelogTitleToRecord)
    }

    @Test
    fun sameVersionRepeatLaunchOrSplitInstall_doesNotShowChangelog() {
        val decision = evaluateAutoShowChangelog(
            savedVersionCode = 316L,
            savedChangelogTitle = "v4.0.0-beta1",
            currentVersionCode = 316L,
            latestChangelogTitle = "v4.0.0-beta1",
            hasPriorUserInstall = true,
            hasPrivacyConsent = true,
            hasChangelogContent = true,
        )
        assertFalse(decision.shouldShowChangelog)
        assertEquals(316L, decision.versionCodeToRecord)
    }

    @Test
    fun sameVersionWithNewChangelogReleaseTitle_showsChangelog() {
        val decision = evaluateAutoShowChangelog(
            savedVersionCode = 316L,
            savedChangelogTitle = "v4.0.0-beta1",
            currentVersionCode = 316L,
            latestChangelogTitle = "v4.0.0-beta2",
            hasPriorUserInstall = true,
            hasPrivacyConsent = true,
            hasChangelogContent = true,
        )
        assertTrue(decision.shouldShowChangelog)
        assertEquals(316L, decision.versionCodeToRecord)
        assertEquals("v4.0.0-beta2", decision.changelogTitleToRecord)
    }

    @Test
    fun downgrade_doesNotShowChangelogButResetsBaselineForFutureUpgrade() {
        val decision = evaluateAutoShowChangelog(
            savedVersionCode = 317L,
            savedChangelogTitle = "v4.0.0-beta2",
            currentVersionCode = 316L,
            latestChangelogTitle = "v4.0.0-beta1",
            hasPriorUserInstall = true,
            hasPrivacyConsent = true,
            hasChangelogContent = true,
        )
        assertFalse(decision.shouldShowChangelog)
        assertEquals(316L, decision.versionCodeToRecord)
        assertEquals("v4.0.0-beta1", decision.changelogTitleToRecord)
    }

    @Test
    fun upgradeWithoutPrivacyConsentOrEmptyChangelog_suppressesPopup() {
        val noConsent = evaluateAutoShowChangelog(
            savedVersionCode = 315L,
            savedChangelogTitle = "v3.9",
            currentVersionCode = 316L,
            latestChangelogTitle = "v4.0.0-beta1",
            hasPriorUserInstall = true,
            hasPrivacyConsent = false,
            hasChangelogContent = true,
        )
        assertFalse(noConsent.shouldShowChangelog)

        val emptyChangelog = evaluateAutoShowChangelog(
            savedVersionCode = 315L,
            savedChangelogTitle = "v3.9",
            currentVersionCode = 316L,
            latestChangelogTitle = null,
            hasPriorUserInstall = true,
            hasPrivacyConsent = true,
            hasChangelogContent = false,
        )
        assertFalse(emptyChangelog.shouldShowChangelog)
    }
}
