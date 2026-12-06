package com.dayanchor.app.domain.policy

/**
 * Pure policy evaluator with deterministic conflict resolution.
 *
 * Priority order when rules overlap:
 * 1. System / emergency / DayAnchor self-exemption -> always Permit.
 * 2. Active WHOLE_APP rule -> BlockWholeApp.
 * 3. Active DAILY_LIMIT rule when quota is exhausted -> BlockWholeApp.
 * 4. Active SELECTIVE_VIEWER rule when foreground viewer is current, visible, and high-confidence -> CloseViewer.
 * 5. Any unknown, stale, low-confidence, or non-matching state -> Permit (never silently fall back to whole-app blocking).
 */
class PolicyEvaluator(
    private val minViewerConfidence: Float = 0.85f,
    private val maxEventAgeMs: Long = 2_000L,
) {
    fun evaluate(
        snapshot: RuleSnapshot,
        context: ForegroundContext,
        nowMs: Long,
    ): PermitOrBlock {
        if (context.packageName in EXEMPT_PACKAGES) {
            return PermitOrBlock.Permit(reasonCode = "SYSTEM_EXEMPT")
        }

        val matchingRules = snapshot.rules.filter { it.enabled && it.packageName == context.packageName }
        if (matchingRules.isEmpty()) {
            return PermitOrBlock.Permit(reasonCode = "NO_ACTIVE_RULE")
        }

        val wholeAppRule = matchingRules.firstOrNull {
            it.kind == RuleKind.WHOLE_APP && isScopeActive(it.scope, snapshot)
        }
        if (wholeAppRule != null) {
            return PermitOrBlock.BlockWholeApp(
                packageName = context.packageName,
                ruleId = wholeAppRule.id,
                reasonCode = "WHOLE_APP_RULE_ACTIVE",
            )
        }

        val dailyLimitRule = matchingRules.firstOrNull { rule ->
            rule.kind == RuleKind.DAILY_LIMIT &&
                isScopeActive(rule.scope, snapshot) &&
                rule.dailyLimitMinutes != null &&
                (snapshot.dailyUsageMinutesByPackage[context.packageName] ?: 0) >= rule.dailyLimitMinutes
        }
        if (dailyLimitRule != null) {
            return PermitOrBlock.BlockWholeApp(
                packageName = context.packageName,
                ruleId = dailyLimitRule.id,
                reasonCode = "DAILY_LIMIT_EXHAUSTED",
            )
        }

        val selectiveRule = matchingRules.firstOrNull {
            it.kind == RuleKind.SELECTIVE_VIEWER && isScopeActive(it.scope, snapshot)
        }
        if (selectiveRule != null) {
            val ageMs = nowMs - context.eventTimestampMs
            if (ageMs < 0L || ageMs > maxEventAgeMs) {
                return PermitOrBlock.Permit(reasonCode = "STALE_VIEWER_EVENT")
            }
            if (!context.isVisibleInForeground) {
                return PermitOrBlock.Permit(reasonCode = "VIEWER_NOT_VISIBLE")
            }
            if (context.viewerId.isNullOrBlank() || context.confidence < minViewerConfidence) {
                return PermitOrBlock.Permit(reasonCode = "LOW_CONFIDENCE_OR_UNKNOWN_VIEWER")
            }
            return PermitOrBlock.CloseViewer(
                packageName = context.packageName,
                viewerId = context.viewerId,
                ruleId = selectiveRule.id,
                returnStrategy = ReturnStrategy.NAVIGATE_BACK_ONCE,
                reasonCode = "SELECTIVE_VIEWER_MATCH",
            )
        }

        return PermitOrBlock.Permit(reasonCode = "SCOPE_INACTIVE")
    }

    private fun isScopeActive(scope: RuleScope, snapshot: RuleSnapshot): Boolean = when (scope) {
        RuleScope.ALWAYS_ON -> true
        RuleScope.TIMED_FOCUS -> snapshot.activeFocusActive
        RuleScope.SCHEDULED -> snapshot.activeScheduleActive
    }

    companion object {
        val EXEMPT_PACKAGES: Set<String> = setOf(
            "com.dayanchor.app",
            "com.android.settings",
            "com.android.systemui",
            "com.android.phone",
            "com.android.dialer",
            "com.google.android.dialer",
            "com.android.emergency",
        )
    }
}

