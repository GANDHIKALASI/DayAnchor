package com.dayanchor.app.ui

import android.app.AppOpsManager
import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.os.Process
import android.provider.Settings
import android.text.TextUtils
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dayanchor.app.DayAnchorApp
import com.dayanchor.app.data.local.InstalledAppInfo
import com.dayanchor.app.data.local.InstalledAppsRepository
import com.dayanchor.app.domain.policy.FocusMode
import com.dayanchor.app.domain.policy.FocusSession
import com.dayanchor.app.domain.policy.FocusSessionState
import com.dayanchor.app.domain.policy.ProtectionHealth
import com.dayanchor.app.domain.policy.ProtectionRuntime
import com.dayanchor.app.domain.policy.Rule
import com.dayanchor.app.domain.policy.RuleKind
import com.dayanchor.app.domain.policy.RuleScope
import com.dayanchor.app.domain.policy.RuleSnapshot
import com.dayanchor.app.domain.policy.computeProtectionHealth
import kotlinx.coroutines.Dispatchers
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
    val installedApps: List<InstalledAppInfo> = emptyList(),
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as DayAnchorApp
    private val store = app.stateStore
    private val blockEventDao = app.database.blockEventDao()
    private val installedAppsRepo = InstalledAppsRepository(application)

    private val selectedDurationMinutes = MutableStateFlow(25)
    private val selectedSubject = MutableStateFlow("General Study")
    private val permissionFlags = MutableStateFlow(false to false) // accessibility to usageAccess
    private val installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())

    private var tickerJob: Job? = null

    val uiState: StateFlow<DayAnchorUiState> = combine(
        store.focusSession,
        store.ruleSnapshot,
        ProtectionRuntime.state,
        permissionFlags,
        blockEventDao.observeCount(),
        selectedDurationMinutes,
        selectedSubject,
        installedApps,
    ) { values ->
        val session = values[0] as FocusSession
        val rawSnapshot = values[1] as RuleSnapshot
        val runtime = values[2] as com.dayanchor.app.domain.policy.ServiceRuntimeState
        @Suppress("UNCHECKED_CAST")
        val perms = values[3] as Pair<Boolean, Boolean>
        val count = values[4] as Int
        val durationMin = values[5] as Int
        val subject = values[6] as String
        @Suppress("UNCHECKED_CAST")
        val apps = values[7] as List<InstalledAppInfo>

        val effectiveSnapshot = rawSnapshot.copy(
            activeFocusActive = session.state == FocusSessionState.RUNNING,
        )
        val health = computeProtectionHealth(
            accessibilityEnabled = perms.first,
            usageAccessEnabled = perms.second,
            runtimeState = runtime,
            snapshot = effectiveSnapshot,
        )

        DayAnchorUiState(
            session = session,
            ruleSnapshot = effectiveSnapshot,
            protectionHealth = health,
            recentBlockCount = count,
            selectedDurationMinutes = durationMin,
            selectedSubject = subject,
            installedApps = apps,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = DayAnchorUiState(),
    )

    init {
        refreshProtectionHealth()
        loadInstalledApps()
    }

    fun refreshProtectionHealth() {
        permissionFlags.value = isAccessibilityServiceEnabled() to isUsageAccessEnabled()
    }

    fun loadInstalledApps() {
        viewModelScope.launch {
            installedApps.value = installedAppsRepo.getLaunchableApps()
        }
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
        saveUpdatedSnapshot(current, updatedRules)
    }

    fun cycleRuleScope(ruleId: String) {
        val current = uiState.value.ruleSnapshot
        val updatedRules = current.rules.map { rule ->
            if (rule.id == ruleId) {
                val nextScope = when (rule.scope) {
                    RuleScope.ALWAYS_ON -> RuleScope.TIMED_FOCUS
                    RuleScope.TIMED_FOCUS -> RuleScope.SCHEDULED
                    RuleScope.SCHEDULED -> RuleScope.ALWAYS_ON
                }
                rule.copy(scope = nextScope)
            } else {
                rule
            }
        }
        saveUpdatedSnapshot(current, updatedRules)
    }

    fun addWholeAppRule(appInfo: InstalledAppInfo, scope: RuleScope) {
        val current = uiState.value.ruleSnapshot
        val existing = current.rules.firstOrNull {
            it.packageName == appInfo.packageName && it.kind == RuleKind.WHOLE_APP
        }
        val updatedRules = if (existing != null) {
            current.rules.map {
                if (it.id == existing.id) it.copy(enabled = true, scope = scope) else it
            }
        } else {
            current.rules + Rule(
                id = "whole_${appInfo.packageName}",
                packageName = appInfo.packageName,
                appLabel = appInfo.label,
                kind = RuleKind.WHOLE_APP,
                scope = scope,
                enabled = true,
            )
        }
        saveUpdatedSnapshot(current, updatedRules)
    }

    fun removeRule(ruleId: String) {
        val current = uiState.value.ruleSnapshot
        val updatedRules = current.rules.filterNot { it.id == ruleId }
        saveUpdatedSnapshot(current, updatedRules)
    }

    fun clearBlockHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            blockEventDao.clearAll()
        }
    }

    private fun saveUpdatedSnapshot(current: RuleSnapshot, updatedRules: List<Rule>) {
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

    private fun isUsageAccessEnabled(): Boolean {
        val context = getApplication<Application>()
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
            ?: return false
        val mode = appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName,
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }
}
