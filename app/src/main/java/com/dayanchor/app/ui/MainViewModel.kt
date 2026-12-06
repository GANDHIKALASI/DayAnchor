package com.dayanchor.app.ui

import android.app.Application
import android.content.ComponentName
import android.provider.Settings
import android.text.TextUtils
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dayanchor.app.DayAnchorApp
import com.dayanchor.app.domain.policy.FocusMode
import com.dayanchor.app.domain.policy.FocusSession
import com.dayanchor.app.domain.policy.FocusSessionState
import com.dayanchor.app.domain.policy.ProtectionHealth
import com.dayanchor.app.domain.policy.ProtectionStatus
import com.dayanchor.app.domain.policy.RuleSnapshot
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class DayAnchorUiState(
    val session: FocusSession = FocusSession(
        id = "idle",
        mode = FocusMode.COUNTDOWN,
        state = FocusSessionState.IDLE,
        subjectTag = "General Study",
        plannedDurationSec = 25 * 60,
    ),
    val ruleSnapshot: RuleSnapshot = RuleSnapshot(
        revision = 1L,
        updatedAtEpochMs = 0L,
        rules = emptyList(),
    ),
    val protectionHealth: ProtectionHealth = ProtectionHealth(),
    val recentBlockCount: Int = 0,
    val selectedDurationMinutes: Int = 25,
    val selectedSubject: String = "General Study",
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as DayAnchorApp
    private val store = app.stateStore
    private val blockEventDao = app.database.blockEventDao()

    private val selectedDurationMinutes = MutableStateFlow(25)
    private val selectedSubject = MutableStateFlow("General Study")
    private val healthState = MutableStateFlow(ProtectionHealth())

    private var tickerJob: Job? = null

    val uiState: StateFlow<DayAnchorUiState> = combine(
        store.focusSession,
        store.ruleSnapshot,
        healthState,
        blockEventDao.observeCount(),
        selectedDurationMinutes,
        selectedSubject,
    ) { values ->
        val session = values[0] as FocusSession
        val snapshot = values[1] as RuleSnapshot
        val health = values[2] as ProtectionHealth
        val count = values[3] as Int
        val durationMin = values[4] as Int
        val subject = values[5] as String
        DayAnchorUiState(
            session = session,
            ruleSnapshot = snapshot,
            protectionHealth = health.copy(desiredRevision = snapshot.revision),
            recentBlockCount = count,
            selectedDurationMinutes = durationMin,
            selectedSubject = subject,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = DayAnchorUiState(),
    )

    init {
        refreshProtectionHealth()
    }

    fun refreshProtectionHealth() {
        val accessibilityEnabled = isAccessibilityServiceEnabled()
        val anyRuleEnabled = uiState.value.ruleSnapshot.rules.any { it.enabled }
        // Until DA-03 binds the AccessibilityService, serviceConnected remains false so the UI
        // never falsely claims active enforcement.
        val status = when {
            !accessibilityEnabled -> ProtectionStatus.NEEDS_PERMISSION
            !anyRuleEnabled -> ProtectionStatus.INACTIVE
            else -> ProtectionStatus.UNSUPPORTED
        }
        healthState.value = healthState.value.copy(
            accessibilityEnabled = accessibilityEnabled,
            serviceConnected = false,
            appliedRevision = 0L,
            status = status,
        )
    }

    fun selectDuration(minutes: Int) {
        selectedDurationMinutes.value = minutes
    }

    fun selectSubject(subject: String) {
        selectedSubject.value = subject
    }

    fun startFocusSession() {
        val durationSec = selectedDurationMinutes.value * 60
        val newSession = FocusSession(
            id = UUID.randomUUID().toString(),
            mode = FocusMode.COUNTDOWN,
            state = FocusSessionState.RUNNING,
            subjectTag = selectedSubject.value,
            plannedDurationSec = durationSec,
            elapsedSec = 0,
            startedAtEpochMs = System.currentTimeMillis(),
            monotonicStartMs = android.os.SystemClock.elapsedRealtime(),
        )
        viewModelScope.launch {
            store.saveFocusSession(newSession)
            startTicker()
        }
    }

    fun pauseOrResumeSession() {
        val current = uiState.value.session
        val nextState = when (current.state) {
            FocusSessionState.RUNNING -> FocusSessionState.PAUSED
            FocusSessionState.PAUSED -> FocusSessionState.RUNNING
            else -> return
        }
        viewModelScope.launch {
            store.saveFocusSession(current.copy(state = nextState))
            if (nextState == FocusSessionState.RUNNING) {
                startTicker()
            } else {
                tickerJob?.cancel()
            }
        }
    }

    fun finishOrCancelSession(completed: Boolean) {
        tickerJob?.cancel()
        val current = uiState.value.session
        val nextState = if (completed) FocusSessionState.COMPLETED else FocusSessionState.INTERRUPTED
        viewModelScope.launch {
            store.saveFocusSession(current.copy(state = nextState))
        }
    }

    fun resetToIdle() {
        tickerJob?.cancel()
        viewModelScope.launch {
            store.saveFocusSession(
                FocusSession(
                    id = "idle",
                    mode = FocusMode.COUNTDOWN,
                    state = FocusSessionState.IDLE,
                    subjectTag = selectedSubject.value,
                    plannedDurationSec = selectedDurationMinutes.value * 60,
                    elapsedSec = 0,
                ),
            )
        }
    }

    fun toggleRule(ruleId: String) {
        val current = uiState.value.ruleSnapshot
        val updatedRules = current.rules.map { rule ->
            if (rule.id == ruleId) rule.copy(enabled = !rule.enabled) else rule
        }
        val updated = current.copy(
            revision = current.revision + 1L,
            updatedAtEpochMs = System.currentTimeMillis(),
            rules = updatedRules,
        )
        viewModelScope.launch {
            store.saveRuleSnapshot(updated)
            refreshProtectionHealth()
        }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = viewModelScope.launch {
            while (true) {
                delay(1_000L)
                val current = uiState.value.session
                if (current.state != FocusSessionState.RUNNING) break
                val nextElapsed = current.elapsedSec + 1
                if (nextElapsed >= current.plannedDurationSec) {
                    store.saveFocusSession(
                        current.copy(
                            elapsedSec = current.plannedDurationSec,
                            state = FocusSessionState.COMPLETED,
                        ),
                    )
                    break
                } else {
                    store.saveFocusSession(current.copy(elapsedSec = nextElapsed))
                }
            }
        }
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val context = getApplication<Application>()
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ) ?: return false
        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabledServices)
        val expectedPackage = context.packageName
        while (splitter.hasNext()) {
            val component = ComponentName.unflattenFromString(splitter.next())
            if (component?.packageName == expectedPackage) {
                return true
            }
        }
        return false
    }
}

