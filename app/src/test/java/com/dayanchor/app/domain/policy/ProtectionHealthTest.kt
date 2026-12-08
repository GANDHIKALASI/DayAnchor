package com.dayanchor.app.domain.policy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProtectionHealthTest {

    private fun rule(
        id: String = "r1",
        scope: RuleScope = RuleScope.ALWAYS_ON,
        enabled: Boolean = true,
    ) = Rule(
        id = id,
        packageName = "com.example.distraction",
        appLabel = "Distraction",
        kind = RuleKind.WHOLE_APP,
        scope = scope,
        enabled = enabled,
    )

    @Test
    fun missingAccessibilityAlwaysReportsNeedsPermissionEvenWithSavedRules() {
        val snapshot = RuleSnapshot(
            revision = 4L,
            updatedAtEpochMs = 1_000L,
            rules = listOf(rule(enabled = true)),
        )
        val health = computeProtectionHealth(
            accessibilityEnabled = false,
            usageAccessEnabled = true,
            runtimeState = ServiceRuntimeState(serviceConnected = false),
            snapshot = snapshot,
        )
        assertEquals(ProtectionStatus.NEEDS_PERMISSION, health.status)
        assertFalse(health.isRuleRevisionSynced)
    }

    @Test
    fun grantedPermissionWithoutBoundServiceReportsUnsupported() {
        val snapshot = RuleSnapshot(
            revision = 4L,
            updatedAtEpochMs = 1_000L,
            rules = listOf(rule(enabled = true)),
        )
        val health = computeProtectionHealth(
            accessibilityEnabled = true,
            usageAccessEnabled = false,
            runtimeState = ServiceRuntimeState(serviceConnected = false),
            snapshot = snapshot,
        )
        assertEquals(ProtectionStatus.UNSUPPORTED, health.status)
        assertFalse(health.isRuleRevisionSynced)
    }

    @Test
    fun connectedServiceWithSyncedAlwaysOnRuleReportsActive() {
        val snapshot = RuleSnapshot(
            revision = 7L,
            updatedAtEpochMs = 1_000L,
            rules = listOf(rule(scope = RuleScope.ALWAYS_ON, enabled = true)),
        )
        val health = computeProtectionHealth(
            accessibilityEnabled = true,
            usageAccessEnabled = false,
            runtimeState = ServiceRuntimeState(
                serviceConnected = true,
                appliedPolicy = AppliedPolicy(
                    acknowledgedRevision = 7L,
                    appliedAtEpochMs = 1_100L,
                    activeRuleIds = listOf("r1"),
                ),
            ),
            snapshot = snapshot,
        )
        assertEquals(ProtectionStatus.ACTIVE, health.status)
        assertTrue(health.isRuleRevisionSynced)
    }

    @Test
    fun timedFocusRuleOutsideFocusSessionReportsScheduled() {
        val snapshot = RuleSnapshot(
            revision = 8L,
            updatedAtEpochMs = 1_000L,
            rules = listOf(rule(scope = RuleScope.TIMED_FOCUS, enabled = true)),
            activeFocusActive = false,
        )
        val health = computeProtectionHealth(
            accessibilityEnabled = true,
            usageAccessEnabled = false,
            runtimeState = ServiceRuntimeState(
                serviceConnected = true,
                appliedPolicy = AppliedPolicy(
                    acknowledgedRevision = 8L,
                    appliedAtEpochMs = 1_100L,
                    activeRuleIds = listOf("r1"),
                ),
            ),
            snapshot = snapshot,
        )
        assertEquals(ProtectionStatus.SCHEDULED, health.status)
        assertTrue(health.isRuleRevisionSynced)
    }

    @Test
    fun connectedServiceWithNoEnabledRulesReportsInactive() {
        val snapshot = RuleSnapshot(
            revision = 9L,
            updatedAtEpochMs = 1_000L,
            rules = listOf(rule(enabled = false)),
        )
        val health = computeProtectionHealth(
            accessibilityEnabled = true,
            usageAccessEnabled = false,
            runtimeState = ServiceRuntimeState(
                serviceConnected = true,
                appliedPolicy = AppliedPolicy(
                    acknowledgedRevision = 9L,
                    appliedAtEpochMs = 1_100L,
                    activeRuleIds = emptyList(),
                ),
            ),
            snapshot = snapshot,
        )
        assertEquals(ProtectionStatus.INACTIVE, health.status)
        assertTrue(health.isRuleRevisionSynced)
    }
}

