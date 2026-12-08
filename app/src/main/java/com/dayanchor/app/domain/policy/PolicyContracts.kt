package com.dayanchor.app.domain.policy

import kotlinx.serialization.Serializable

/**
 * Lifecycle states for a focus session.
 */
@Serializable
enum class FocusSessionState {
    IDLE,
    RUNNING,
    PAUSED,
    COMPLETED,
    INTERRUPTED,
}

/**
 * Supported timer modes for focus sessions.
 */
@Serializable
enum class FocusMode {
    COUNTDOWN,
    STOPWATCH,
    POMODORO,
}

/**
 * Phases inside a Pomodoro cycle.
 */
@Serializable
enum class PomodoroPhase {
    FOCUS,
    SHORT_BREAK,
    LONG_BREAK,
}

/**
 * Configurable Pomodoro cycle parameters.
 */
@Serializable
data class PomodoroConfig(
    val focusMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val roundsBeforeLongBreak: Int = 4,
)

/**
 * Authoritative persisted focus session model.
 */
@Serializable
data class FocusSession(
    val id: String,
    val mode: FocusMode,
    val state: FocusSessionState,
    val subjectTag: String? = null,
    val plannedDurationSec: Int = 25 * 60,
    val elapsedSec: Int = 0,
    val startedAtEpochMs: Long? = null,
    val monotonicStartMs: Long? = null,
    val strictMode: Boolean = false,
    val strictEndEpochMs: Long? = null,
    val pomodoroPhase: PomodoroPhase = PomodoroPhase.FOCUS,
    val currentRound: Int = 1,
    val pomodoroConfig: PomodoroConfig = PomodoroConfig(),
) {
    val isFocusProtectionActive: Boolean
        get() = state == FocusSessionState.RUNNING &&
            (mode != FocusMode.POMODORO || pomodoroPhase == PomodoroPhase.FOCUS)

    val isStrictLockedNow: Boolean
        get() = strictMode &&
            (state == FocusSessionState.RUNNING || state == FocusSessionState.PAUSED)
}

/**
 * When a protection rule applies.
 */
@Serializable
enum class RuleScope {
    ALWAYS_ON,
    TIMED_FOCUS,
    SCHEDULED,
}

/**
 * Distinct protection mechanisms. Selective viewer protection and whole-app blocking
 * are kept strictly separate.
 */
@Serializable
enum class RuleKind {
    WHOLE_APP,
    SELECTIVE_VIEWER,
    DAILY_LIMIT,
}

/**
 * User-configured protection rule.
 */
@Serializable
data class Rule(
    val id: String,
    val packageName: String,
    val appLabel: String,
    val kind: RuleKind,
    val scope: RuleScope,
    val enabled: Boolean,
    val dailyLimitMinutes: Int? = null,
)

/**
 * Immutable snapshot of desired rules and runtime conditions used for pure policy evaluation.
 */
@Serializable
data class RuleSnapshot(
    val revision: Long,
    val updatedAtEpochMs: Long,
    val rules: List<Rule>,
    val activeFocusActive: Boolean = false,
    val activeScheduleActive: Boolean = false,
    val strictModeActive: Boolean = false,
    val dailyUsageMinutesByPackage: Map<String, Int> = emptyMap(),
)

/**
 * Observed foreground window/viewer context produced by an adapter or service.
 */
data class ForegroundContext(
    val packageName: String,
    val appVersionName: String? = null,
    val viewerId: String? = null,
    val confidence: Float = 0f,
    val isVisibleInForeground: Boolean = false,
    val eventTimestampMs: Long = 0L,
)

/**
 * How a selective viewer closure returns the user to the previous useful screen.
 */
enum class ReturnStrategy {
    NAVIGATE_BACK_ONCE,
    RETURN_HOME,
}

/**
 * Output of pure policy evaluation.
 */
sealed interface PermitOrBlock {
    val reasonCode: String

    data class Permit(override val reasonCode: String) : PermitOrBlock

    data class BlockWholeApp(
        val packageName: String,
        val ruleId: String,
        override val reasonCode: String,
    ) : PermitOrBlock

    data class CloseViewer(
        val packageName: String,
        val viewerId: String,
        val ruleId: String,
        val returnStrategy: ReturnStrategy,
        override val reasonCode: String,
    ) : PermitOrBlock
}

/**
 * Per-app adapter contract for detecting short-video viewers without blocking useful app surfaces.
 */
interface AppViewerAdapter {
    val packageName: String
    val adapterVersion: String
    val supportedSurfaces: List<String>

    fun supportsVersion(appVersionName: String?): Boolean
}

/**
 * Service acknowledgement of the rule revision currently enforced.
 */
@Serializable
data class AppliedPolicy(
    val acknowledgedRevision: Long,
    val appliedAtEpochMs: Long,
    val activeRuleIds: List<String>,
)

/**
 * Live protection state surfaced to the UI.
 * Checked preferences and verified OS enforcement must remain visibly distinct.
 */
enum class ProtectionStatus {
    ACTIVE,
    SCHEDULED,
    INACTIVE,
    UNSUPPORTED,
    NEEDS_PERMISSION,
}

/**
 * Combined OS permission, service binding, and rule-revision health.
 */
data class ProtectionHealth(
    val accessibilityEnabled: Boolean = false,
    val usageAccessEnabled: Boolean = false,
    val serviceConnected: Boolean = false,
    val desiredRevision: Long = 0L,
    val appliedRevision: Long = 0L,
    val status: ProtectionStatus = ProtectionStatus.NEEDS_PERMISSION,
    val lastError: String? = null,
) {
    val isRuleRevisionSynced: Boolean
        get() = serviceConnected && appliedRevision == desiredRevision
}

/**
 * Redacted, local-only record of a protection outcome.
 */
@Serializable
data class BlockEvent(
    val id: String,
    val timestampEpochMs: Long,
    val packageName: String,
    val ruleKind: RuleKind,
    val outcome: String,
    val reasonCode: String,
)

