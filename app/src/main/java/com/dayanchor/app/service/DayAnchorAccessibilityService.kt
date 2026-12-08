package com.dayanchor.app.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import com.dayanchor.app.DayAnchorApp
import com.dayanchor.app.data.local.BlockEventEntity
import com.dayanchor.app.domain.policy.AppliedPolicy
import com.dayanchor.app.domain.policy.FocusSessionState
import com.dayanchor.app.domain.policy.ForegroundContext
import com.dayanchor.app.domain.policy.PermitOrBlock
import com.dayanchor.app.domain.policy.PolicyEvaluator
import com.dayanchor.app.domain.policy.ProtectionRuntime
import com.dayanchor.app.domain.policy.RuleKind
import com.dayanchor.app.domain.policy.RuleSnapshot
import com.dayanchor.app.ui.BlockedShieldActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class DayAnchorAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val evaluator = PolicyEvaluator()

    @Volatile
    private var currentSnapshot: RuleSnapshot? = null

    @Volatile
    private var remainingFocusSeconds: Int? = null

    private val lastShieldAtMsByPackage = ConcurrentHashMap<String, Long>()

    override fun onServiceConnected() {
        super.onServiceConnected()
        ProtectionRuntime.onServiceConnected()

        val app = application as DayAnchorApp
        serviceScope.launch {
            combine(
                app.stateStore.ruleSnapshot,
                app.stateStore.focusSession,
            ) { snapshot, session ->
                val focusActive = session.state == FocusSessionState.RUNNING
                val remaining = if (focusActive) {
                    (session.plannedDurationSec - session.elapsedSec).coerceAtLeast(0)
                } else {
                    null
                }
                snapshot.copy(activeFocusActive = focusActive) to remaining
            }.collect { (effectiveSnapshot, remaining) ->
                currentSnapshot = effectiveSnapshot
                remainingFocusSeconds = remaining
                ProtectionRuntime.onPolicyApplied(
                    AppliedPolicy(
                        acknowledgedRevision = effectiveSnapshot.revision,
                        appliedAtEpochMs = System.currentTimeMillis(),
                        activeRuleIds = effectiveSnapshot.rules
                            .filter { it.enabled }
                            .map { it.id },
                    ),
                )
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val eventType = event.eventType
        if (eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            eventType != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED
        ) {
            return
        }

        val packageName = event.packageName?.toString()?.trim().orEmpty()
        if (packageName.isEmpty() || packageName in PolicyEvaluator.EXEMPT_PACKAGES) {
            return
        }

        val snapshot = currentSnapshot ?: return
        val nowMs = System.currentTimeMillis()
        val context = ForegroundContext(
            packageName = packageName,
            viewerId = null, // Populated by DA-04 / DA-05 adapters.
            confidence = 0f,
            isVisibleInForeground = true,
            eventTimestampMs = nowMs,
        )

        when (val decision = evaluator.evaluate(snapshot, context, nowMs)) {
            is PermitOrBlock.BlockWholeApp -> handleWholeAppBlock(snapshot, decision, nowMs)
            is PermitOrBlock.CloseViewer -> {
                // Handled in DA-04 / DA-05 once viewer adapters are attached.
            }
            is PermitOrBlock.Permit -> Unit
        }
    }

    private fun handleWholeAppBlock(
        snapshot: RuleSnapshot,
        decision: PermitOrBlock.BlockWholeApp,
        nowMs: Long,
    ) {
        val lastAt = lastShieldAtMsByPackage[decision.packageName] ?: 0L
        if (nowMs - lastAt < SHIELD_COOLDOWN_MS) return
        lastShieldAtMsByPackage[decision.packageName] = nowMs

        val appLabel = snapshot.rules
            .firstOrNull { it.id == decision.ruleId }
            ?.appLabel
            ?: decision.packageName

        val app = application as DayAnchorApp
        serviceScope.launch(Dispatchers.IO) {
            app.database.blockEventDao().insert(
                BlockEventEntity(
                    id = UUID.randomUUID().toString(),
                    timestampEpochMs = nowMs,
                    packageName = decision.packageName,
                    ruleKind = RuleKind.WHOLE_APP.name,
                    outcome = "SHIELD_SHOWN",
                    reasonCode = decision.reasonCode,
                ),
            )
        }

        val shieldIntent = Intent(this, BlockedShieldActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP,
            )
            putExtra(BlockedShieldActivity.EXTRA_PACKAGE_NAME, decision.packageName)
            putExtra(BlockedShieldActivity.EXTRA_APP_LABEL, appLabel)
            putExtra(BlockedShieldActivity.EXTRA_REASON_CODE, decision.reasonCode)
            remainingFocusSeconds?.let {
                putExtra(BlockedShieldActivity.EXTRA_REMAINING_SECONDS, it)
            }
        }
        startActivity(shieldIntent)
    }

    override fun onInterrupt() {
        ProtectionRuntime.onServiceError("Accessibility service interrupted")
    }

    override fun onUnbind(intent: Intent?): Boolean {
        ProtectionRuntime.onServiceDisconnected()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        ProtectionRuntime.onServiceDisconnected()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val SHIELD_COOLDOWN_MS = 800L
    }
}

