package com.dayanchor.app.domain.policy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PolicyEvaluatorTest {

    private val evaluator = PolicyEvaluator(minViewerConfidence = 0.85f, maxEventAgeMs = 2_000L)

    private fun selectiveInstagramRule(scope: RuleScope = RuleScope.ALWAYS_ON) = Rule(
        id = "rule_ig_selective",
        packageName = "com.instagram.android",
        appLabel = "Instagram",
        kind = RuleKind.SELECTIVE_VIEWER,
        scope = scope,
        enabled = true,
    )

    private fun wholeInstagramRule(scope: RuleScope = RuleScope.TIMED_FOCUS) = Rule(
        id = "rule_ig_whole",
        packageName = "com.instagram.android",
        appLabel = "Instagram",
        kind = RuleKind.WHOLE_APP,
        scope = scope,
        enabled = true,
    )

    @Test
    fun systemAndEmergencyPackagesAreAlwaysPermitted() {
        val snapshot = RuleSnapshot(
            revision = 1L,
            updatedAtEpochMs = 1_000L,
            rules = listOf(
                Rule(
                    id = "bad_rule",
                    packageName = "com.android.settings",
                    appLabel = "Settings",
                    kind = RuleKind.WHOLE_APP,
                    scope = RuleScope.ALWAYS_ON,
                    enabled = true,
                ),
            ),
        )
        val result = evaluator.evaluate(
            snapshot = snapshot,
            context = ForegroundContext(packageName = "com.android.settings", eventTimestampMs = 1_000L),
            nowMs = 1_100L,
        )
        assertEquals(PermitOrBlock.Permit("SYSTEM_EXEMPT"), result)
    }

    @Test
    fun selectiveViewerClosesOnFreshHighConfidenceVisibleMatch() {
        val snapshot = RuleSnapshot(
            revision = 2L,
            updatedAtEpochMs = 1_000L,
            rules = listOf(selectiveInstagramRule()),
        )
        val result = evaluator.evaluate(
            snapshot = snapshot,
            context = ForegroundContext(
                packageName = "com.instagram.android",
                viewerId = "instagram_reels_viewer",
                confidence = 0.95f,
                isVisibleInForeground = true,
                eventTimestampMs = 5_000L,
            ),
            nowMs = 5_200L,
        )
        assertTrue(result is PermitOrBlock.CloseViewer)
        val close = result as PermitOrBlock.CloseViewer
        assertEquals("instagram_reels_viewer", close.viewerId)
        assertEquals(ReturnStrategy.NAVIGATE_BACK_ONCE, close.returnStrategy)
    }

    @Test
    fun unknownOrLowConfidenceViewerNeverFallsBackToWholeAppBlock() {
        val snapshot = RuleSnapshot(
            revision = 3L,
            updatedAtEpochMs = 1_000L,
            rules = listOf(selectiveInstagramRule()),
        )
        val lowConf = evaluator.evaluate(
            snapshot = snapshot,
            context = ForegroundContext(
                packageName = "com.instagram.android",
                viewerId = "instagram_reels_viewer",
                confidence = 0.50f,
                isVisibleInForeground = true,
                eventTimestampMs = 5_000L,
            ),
            nowMs = 5_100L,
        )
        assertEquals(PermitOrBlock.Permit("LOW_CONFIDENCE_OR_UNKNOWN_VIEWER"), lowConf)

        val missingViewer = evaluator.evaluate(
            snapshot = snapshot,
            context = ForegroundContext(
                packageName = "com.instagram.android",
                viewerId = null,
                confidence = 1.0f,
                isVisibleInForeground = true,
                eventTimestampMs = 5_000L,
            ),
            nowMs = 5_100L,
        )
        assertEquals(PermitOrBlock.Permit("LOW_CONFIDENCE_OR_UNKNOWN_VIEWER"), missingViewer)
    }

    @Test
    fun staleOrInvisibleViewerEventsArePermitted() {
        val snapshot = RuleSnapshot(
            revision = 4L,
            updatedAtEpochMs = 1_000L,
            rules = listOf(selectiveInstagramRule()),
        )
        val stale = evaluator.evaluate(
            snapshot = snapshot,
            context = ForegroundContext(
                packageName = "com.instagram.android",
                viewerId = "instagram_reels_viewer",
                confidence = 0.99f,
                isVisibleInForeground = true,
                eventTimestampMs = 1_000L,
            ),
            nowMs = 5_000L,
        )
        assertEquals(PermitOrBlock.Permit("STALE_VIEWER_EVENT"), stale)

        val invisible = evaluator.evaluate(
            snapshot = snapshot,
            context = ForegroundContext(
                packageName = "com.instagram.android",
                viewerId = "instagram_reels_viewer",
                confidence = 0.99f,
                isVisibleInForeground = false,
                eventTimestampMs = 5_000L,
            ),
            nowMs = 5_100L,
        )
        assertEquals(PermitOrBlock.Permit("VIEWER_NOT_VISIBLE"), invisible)
    }

    @Test
    fun wholeAppRuleOverridesSelectiveRuleWhenActive() {
        val snapshot = RuleSnapshot(
            revision = 5L,
            updatedAtEpochMs = 1_000L,
            rules = listOf(selectiveInstagramRule(), wholeInstagramRule(RuleScope.TIMED_FOCUS)),
            activeFocusActive = true,
        )
        val result = evaluator.evaluate(
            snapshot = snapshot,
            context = ForegroundContext(
                packageName = "com.instagram.android",
                viewerId = "instagram_reels_viewer",
                confidence = 0.99f,
                isVisibleInForeground = true,
                eventTimestampMs = 5_000L,
            ),
            nowMs = 5_100L,
        )
        assertTrue(result is PermitOrBlock.BlockWholeApp)
        assertEquals("WHOLE_APP_RULE_ACTIVE", result.reasonCode)
    }

    @Test
    fun dailyLimitExhaustionBlocksWholeApp() {
        val limitRule = Rule(
            id = "rule_yt_limit",
            packageName = "com.google.android.youtube",
            appLabel = "YouTube",
            kind = RuleKind.DAILY_LIMIT,
            scope = RuleScope.ALWAYS_ON,
            enabled = true,
            dailyLimitMinutes = 30,
        )
        val underLimit = RuleSnapshot(
            revision = 6L,
            updatedAtEpochMs = 1_000L,
            rules = listOf(limitRule),
            dailyUsageMinutesByPackage = mapOf("com.google.android.youtube" to 29),
        )
        val underResult = evaluator.evaluate(
            snapshot = underLimit,
            context = ForegroundContext(packageName = "com.google.android.youtube", eventTimestampMs = 5_000L),
            nowMs = 5_100L,
        )
        assertEquals(PermitOrBlock.Permit("SCOPE_INACTIVE"), underResult)

        val exhausted = underLimit.copy(
            dailyUsageMinutesByPackage = mapOf("com.google.android.youtube" to 30),
        )
        val exhaustedResult = evaluator.evaluate(
            snapshot = exhausted,
            context = ForegroundContext(packageName = "com.google.android.youtube", eventTimestampMs = 5_000L),
            nowMs = 5_100L,
        )
        assertTrue(exhaustedResult is PermitOrBlock.BlockWholeApp)
        assertEquals("DAILY_LIMIT_EXHAUSTED", exhaustedResult.reasonCode)
    }
}

