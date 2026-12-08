package com.dayanchor.app.domain.policy

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Live runtime state reported by [com.dayanchor.app.service.DayAnchorAccessibilityService].
 */
data class ServiceRuntimeState(
    val serviceConnected: Boolean = false,
    val appliedPolicy: AppliedPolicy? = null,
    val lastError: String? = null,
)

/**
 * Process-local bridge between the AccessibilityService and UI ViewModels.
 */
object ProtectionRuntime {
    private val _state = MutableStateFlow(ServiceRuntimeState())
    val state: StateFlow<ServiceRuntimeState> = _state.asStateFlow()

    @Volatile
    private var activeToken: Any? = null

    fun onServiceConnected(token: Any) {
        activeToken = token
        _state.value = _state.value.copy(
            serviceConnected = true,
            lastError = null,
        )
    }

    fun onPolicyApplied(token: Any, policy: AppliedPolicy) {
        if (activeToken !== token) return
        _state.value = _state.value.copy(
            serviceConnected = true,
            appliedPolicy = policy,
            lastError = null,
        )
    }

    fun onServiceError(message: String) {
        _state.value = _state.value.copy(lastError = message)
    }

    fun onServiceDisconnected(token: Any) {
        if (activeToken !== token) return
        activeToken = null
        _state.value = ServiceRuntimeState(
            serviceConnected = false,
            appliedPolicy = null,
            lastError = null,
        )
    }
}

/**
 * Pure health calculation that keeps checked preferences visibly distinct from
 * verified OS permission and service-bound enforcement.
 */
fun computeProtectionHealth(
    accessibilityEnabled: Boolean,
    usageAccessEnabled: Boolean,
    runtimeState: ServiceRuntimeState,
    snapshot: RuleSnapshot,
): ProtectionHealth {
    val enabledRules = snapshot.rules.filter { it.enabled }
    val appliedRev = runtimeState.appliedPolicy?.acknowledgedRevision ?: 0L
    val hasActiveRuleNow = enabledRules.any { rule ->
        when (rule.scope) {
            RuleScope.ALWAYS_ON -> true
            RuleScope.TIMED_FOCUS -> snapshot.activeFocusActive
            RuleScope.SCHEDULED -> snapshot.activeScheduleActive
        }
    }
    val hasScheduledOrTimedOnly = enabledRules.isNotEmpty() && !hasActiveRuleNow

    val status = when {
        !accessibilityEnabled -> ProtectionStatus.NEEDS_PERMISSION
        !runtimeState.serviceConnected -> ProtectionStatus.UNSUPPORTED
        enabledRules.isEmpty() -> ProtectionStatus.INACTIVE
        hasActiveRuleNow -> ProtectionStatus.ACTIVE
        hasScheduledOrTimedOnly -> ProtectionStatus.SCHEDULED
        else -> ProtectionStatus.INACTIVE
    }

    return ProtectionHealth(
        accessibilityEnabled = accessibilityEnabled,
        usageAccessEnabled = usageAccessEnabled,
        serviceConnected = runtimeState.serviceConnected,
        desiredRevision = snapshot.revision,
        appliedRevision = appliedRev,
        status = status,
        lastError = runtimeState.lastError,
    )
}

