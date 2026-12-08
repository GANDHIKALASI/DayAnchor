package com.dayanchor.app.ui

import android.app.AppOpsManager
import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Process
import android.os.SystemClock
import android.provider.Settings
import android.text.TextUtils
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dayanchor.app.DayAnchorApp
import com.dayanchor.app.audio.FocusAudioEngine
import com.dayanchor.app.data.local.FocusHistoryEntity
import com.dayanchor.app.data.local.InstalledAppInfo
import com.dayanchor.app.data.local.InstalledAppsRepository
import com.dayanchor.app.data.local.LocalStateStore
import com.dayanchor.app.data.local.StudyStampEntity
import com.dayanchor.app.data.local.UsageQuotaRepository
import com.dayanchor.app.data.remote.FocusGroupClient
import com.dayanchor.app.data.remote.FocusGroupConfig
import com.dayanchor.app.data.remote.RoomLeaderboardResponse
import com.dayanchor.app.domain.backup.BackupHistoryItem
import com.dayanchor.app.domain.backup.BackupSerializer
import com.dayanchor.app.domain.backup.DayAnchorBackup
import com.dayanchor.app.domain.insights.AppCategory
import com.dayanchor.app.domain.insights.AppUsageSummary
import com.dayanchor.app.domain.insights.CategoryBreakdown
import com.dayanchor.app.domain.insights.DayFocusTotal
import com.dayanchor.app.domain.insights.InsightsCalculator
import com.dayanchor.app.domain.insights.SubjectFocusTotal
import com.dayanchor.app.domain.media.FocusSoundId
import com.dayanchor.app.domain.media.StudyAppearancePrefs
import com.dayanchor.app.domain.media.StudyThemeId
import com.dayanchor.app.domain.policy.FocusMode
import com.dayanchor.app.domain.policy.FocusSchedule
import com.dayanchor.app.domain.policy.FocusSession
import com.dayanchor.app.domain.policy.FocusSessionState
import com.dayanchor.app.domain.policy.FocusTimerEngine
import com.dayanchor.app.domain.policy.OnboardingProfile
import com.dayanchor.app.domain.policy.PomodoroConfig
import com.dayanchor.app.domain.policy.ProtectionHealth
import com.dayanchor.app.domain.policy.ProtectionRuntime
import com.dayanchor.app.domain.policy.Rule
import com.dayanchor.app.domain.policy.RuleKind
import com.dayanchor.app.domain.policy.RuleScope
import com.dayanchor.app.domain.policy.RuleSnapshot
import com.dayanchor.app.domain.policy.ScheduleEvaluator
import com.dayanchor.app.domain.policy.ServiceRuntimeState
import com.dayanchor.app.domain.policy.WebsitePolicyConfig
import com.dayanchor.app.domain.policy.YouTubeStudyConfig
import com.dayanchor.app.domain.policy.computeProtectionHealth
import com.dayanchor.app.service.FocusNotificationManager
import com.dayanchor.app.widget.DayAnchorWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

data class DayAnchorUiState(
    val session: FocusSession = LocalStateStore.defaultFocusSession(),
    val ruleSnapshot: RuleSnapshot = RuleSnapshot(
        revision = 1L,
        updatedAtEpochMs = 0L,
        rules = emptyList(),
    ),
    val protectionHealth: ProtectionHealth = ProtectionHealth(),
    val recentBlockCount: Int = 0,
    val selectedMode: FocusMode = FocusMode.COUNTDOWN,
    val selectedDurationMinutes: Int = 25,
    val selectedSubject: String = "General Study",
    val strictModeSelected: Boolean = false,
    val pomodoroConfig: PomodoroConfig = PomodoroConfig(),
    val subjects: List<String> = LocalStateStore.DEFAULT_SUBJECTS,
    val dailyGoalMinutes: Int = 120,
    val todayFocusedSeconds: Int = 0,
    val focusHistory: List<FocusHistoryEntity> = emptyList(),
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val appearancePrefs: StudyAppearancePrefs = StudyAppearancePrefs(),
    val youtubeStudyConfig: YouTubeStudyConfig = YouTubeStudyConfig(),
    val websitePolicyConfig: WebsitePolicyConfig = WebsitePolicyConfig(),
    val schedules: List<FocusSchedule> = emptyList(),
    val activeSchedule: FocusSchedule? = null,
    val streakDays: Int = 0,
    val subjectTotals: List<SubjectFocusTotal> = emptyList(),
    val last7DaysFocus: List<DayFocusTotal> = emptyList(),
    val appUsageList: List<AppUsageSummary> = emptyList(),
    val categoryBreakdown: CategoryBreakdown = CategoryBreakdown(),
    val appCategoryOverrides: Map<String, AppCategory> = emptyMap(),
    val focusGroupConfig: FocusGroupConfig = FocusGroupConfig(),
    val backupStatusMessage: String? = null,
    val groupRoom: RoomLeaderboardResponse? = null,
    val groupStatusMessage: String? = null,
    val onboardingProfile: OnboardingProfile = OnboardingProfile(),
    val nudgesEnabled: Boolean = true,
    val studyStamps: List<StudyStampEntity> = emptyList(),
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as DayAnchorApp
    private val store = app.stateStore
    private val blockEventDao = app.database.blockEventDao()
    private val focusHistoryDao = app.database.focusHistoryDao()
    private val studyStampDao = app.database.studyStampDao()
    private val installedAppsRepo = InstalledAppsRepository(application)
    private val usageQuotaRepo = UsageQuotaRepository(application)
    private val audioEngine = FocusAudioEngine(application)
    private val groupClient = FocusGroupClient()
    private val notificationManager = FocusNotificationManager(application)

    private val selectedMode = MutableStateFlow(FocusMode.COUNTDOWN)
    private val selectedDurationMinutes = MutableStateFlow(25)
    private val selectedSubject = MutableStateFlow("General Study")
    private val strictModeSelected = MutableStateFlow(false)
    private val permissionFlags = MutableStateFlow(false to false)
    private val installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    private val backupStatusMessage = MutableStateFlow<String?>(null)
    private val groupStatusState = MutableStateFlow<Pair<RoomLeaderboardResponse?, String?>>(null to null)

    private var tickerJob: Job? = null

    private val todayKey: String
        get() = LocalDate.now().toString()

    private val timerPreferencesFlow = combine(
        selectedMode,
        selectedDurationMinutes,
        selectedSubject,
        strictModeSelected,
        store.pomodoroConfig,
    ) { mode, durationMin, subject, strict, pomoConfig ->
        TimerSelections(mode, durationMin, subject, strict, pomoConfig)
    }

    private val studyAndWebFlow = combine(
        store.youtubeStudyConfig,
        store.websitePolicyConfig,
        store.schedules,
        store.appCategoryOverrides,
        store.focusGroupConfig,
    ) { ytStudy, webPolicy, schedules, catOverrides, groupCfg ->
        StudyWebSchedState(ytStudy, webPolicy, schedules, catOverrides, groupCfg)
    }

    private val extraUiFlow = combine(
        backupStatusMessage,
        groupStatusState,
        store.onboardingProfile,
        store.nudgesEnabled,
        studyStampDao.observeRecent(30),
    ) { backupMsg, groupPair, onboarding, nudges, stamps ->
        ExtraUiState(backupMsg, groupPair, onboarding, nudges, stamps)
    }

    private val progressDataFlow = combine(
        store.subjects,
        store.dailyGoalMinutes,
        focusHistoryDao.observeTotalSecondsForDate(todayKey),
        focusHistoryDao.observeAll(),
        store.appearancePrefs,
        studyAndWebFlow,
        extraUiFlow,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val subjects = values[0] as List<String>
        val goalMin = values[1] as Int
        val todaySec = values[2] as Int
        @Suppress("UNCHECKED_CAST")
        val history = values[3] as List<FocusHistoryEntity>
        val appearance = values[4] as StudyAppearancePrefs
        val studyWebSched = values[5] as StudyWebSchedState
        val extra = values[6] as ExtraUiState
        ProgressData(
            subjects = subjects,
            dailyGoalMinutes = goalMin,
            todayFocusedSeconds = todaySec,
            history = history,
            appearancePrefs = appearance,
            youtubeStudyConfig = studyWebSched.ytStudy,
            websitePolicyConfig = studyWebSched.webPolicy,
            schedules = studyWebSched.schedules,
            categoryOverrides = studyWebSched.categoryOverrides,
            focusGroupConfig = studyWebSched.focusGroupConfig,
            backupStatusMessage = extra.backupMessage,
            groupRoom = extra.groupPair.first,
            groupStatusMessage = extra.groupPair.second,
            onboardingProfile = extra.onboarding,
            nudgesEnabled = extra.nudgesEnabled,
            studyStamps = extra.stamps,
        )
    }

    val uiState: StateFlow<DayAnchorUiState> = combine(
        store.focusSession,
        store.ruleSnapshot,
        ProtectionRuntime.state,
        permissionFlags,
        blockEventDao.observeCount(),
        timerPreferencesFlow,
        progressDataFlow,
        installedApps,
    ) { values ->
        val session = values[0] as FocusSession
        val rawSnapshot = values[1] as RuleSnapshot
        val runtime = values[2] as ServiceRuntimeState
        @Suppress("UNCHECKED_CAST")
        val perms = values[3] as Pair<Boolean, Boolean>
        val blockCount = values[4] as Int
        val timerSel = values[5] as TimerSelections
        val progress = values[6] as ProgressData
        @Suppress("UNCHECKED_CAST")
        val apps = values[7] as List<InstalledAppInfo>

        val nowMs = System.currentTimeMillis()
        val activeSched = ScheduleEvaluator.findActiveSchedule(progress.schedules, nowMs)
        val usageByPkg = if (perms.second) {
            usageQuotaRepo.getTodayUsageMinutesByPackage(nowMs)
        } else {
            emptyMap()
        }
        val labelByPkg = apps.associate { it.packageName to it.label }
        val appUsageSummaries = usageByPkg.entries
            .filter { it.value > 0 }
            .map { (pkg, mins) ->
                AppUsageSummary(
                    packageName = pkg,
                    appLabel = labelByPkg[pkg] ?: pkg,
                    minutesToday = mins,
                    category = InsightsCalculator.classifyPackage(pkg, progress.categoryOverrides),
                )
            }
            .sortedByDescending { it.minutesToday }
            .take(12)
        val catBreakdown = InsightsCalculator.computeCategoryBreakdown(appUsageSummaries)
        val todayLocal = LocalDate.now()
        val streak = InsightsCalculator.computeStreakDays(progress.history, todayLocal)
        val subjectTotals = InsightsCalculator.computeSubjectTotalsMinutes(progress.history)
        val last7Days = InsightsCalculator.computeLast7DaysMinutes(progress.history, todayLocal)
        val effectiveSnapshot = rawSnapshot.copy(
            activeFocusActive = session.isFocusProtectionActive,
            activeScheduleActive = activeSched != null,
            strictModeActive = session.isStrictLockedNow,
            dailyUsageMinutesByPackage = usageByPkg,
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
            recentBlockCount = blockCount,
            selectedMode = timerSel.mode,
            selectedDurationMinutes = timerSel.durationMinutes,
            selectedSubject = timerSel.subject,
            strictModeSelected = timerSel.strictMode,
            pomodoroConfig = timerSel.pomodoroConfig,
            subjects = progress.subjects,
            dailyGoalMinutes = progress.dailyGoalMinutes,
            todayFocusedSeconds = progress.todayFocusedSeconds,
            focusHistory = progress.history.take(20),
            installedApps = apps,
            appearancePrefs = progress.appearancePrefs,
            youtubeStudyConfig = progress.youtubeStudyConfig,
            websitePolicyConfig = progress.websitePolicyConfig,
            schedules = progress.schedules,
            activeSchedule = activeSched,
            streakDays = streak,
            subjectTotals = subjectTotals,
            last7DaysFocus = last7Days,
            appUsageList = appUsageSummaries,
            categoryBreakdown = catBreakdown,
            appCategoryOverrides = progress.categoryOverrides,
            focusGroupConfig = progress.focusGroupConfig,
            backupStatusMessage = progress.backupStatusMessage,
            groupRoom = progress.groupRoom,
            groupStatusMessage = progress.groupStatusMessage,
            onboardingProfile = progress.onboardingProfile,
            nudgesEnabled = progress.nudgesEnabled,
            studyStamps = progress.studyStamps,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = DayAnchorUiState(),
    )

    init {
        refreshProtectionHealth()
        loadInstalledApps()
        viewModelScope.launch {
            combine(store.focusSession, store.appearancePrefs) { session, prefs ->
                session to prefs
            }.collect { (session, prefs) ->
                audioEngine.updatePlayback(
                    soundId = prefs.soundId,
                    volume = prefs.soundVolume,
                    muted = prefs.soundMuted,
                    shouldPlay = session.state == FocusSessionState.RUNNING,
                )
            }
        }
    }

    override fun onCleared() {
        audioEngine.release()
        super.onCleared()
    }

    fun refreshProtectionHealth() {
        permissionFlags.value = isAccessibilityServiceEnabled() to isUsageAccessEnabled()
    }

    fun loadInstalledApps() {
        viewModelScope.launch {
            installedApps.value = installedAppsRepo.getLaunchableApps()
        }
    }

    fun selectMode(mode: FocusMode) {
        selectedMode.value = mode
    }

    fun selectDuration(minutes: Int) {
        selectedDurationMinutes.value = minutes
    }

    fun selectSubject(subject: String) {
        selectedSubject.value = subject
    }

    fun setStrictModeSelected(enabled: Boolean) {
        strictModeSelected.value = enabled
    }

    fun updatePomodoroConfig(config: PomodoroConfig) {
        viewModelScope.launch {
            store.savePomodoroConfig(config)
        }
    }

    fun selectTheme(themeId: StudyThemeId) {
        val current = uiState.value.appearancePrefs
        viewModelScope.launch {
            store.saveAppearancePrefs(current.copy(themeId = themeId))
        }
    }

    fun selectSound(soundId: FocusSoundId) {
        val current = uiState.value.appearancePrefs
        viewModelScope.launch {
            store.saveAppearancePrefs(current.copy(soundId = soundId, soundMuted = false))
        }
    }

    fun setSoundVolume(volume: Float) {
        val current = uiState.value.appearancePrefs
        viewModelScope.launch {
            store.saveAppearancePrefs(current.copy(soundVolume = volume.coerceIn(0f, 1f), soundMuted = false))
        }
    }

    fun toggleSoundMute() {
        val current = uiState.value.appearancePrefs
        viewModelScope.launch {
            store.saveAppearancePrefs(current.copy(soundMuted = !current.soundMuted))
        }
    }

    fun toggleYouTubeStudyMode(enabled: Boolean) {
        if (uiState.value.session.isStrictLockedNow) return
        val current = uiState.value.youtubeStudyConfig
        viewModelScope.launch {
            store.saveYouTubeStudyConfig(current.copy(enabled = enabled))
        }
    }

    fun addYouTubeStudyChannel(channel: String) {
        val trimmed = channel.trim()
        if (trimmed.isEmpty()) return
        val current = uiState.value.youtubeStudyConfig
        if (current.allowedChannels.any { it.equals(trimmed, ignoreCase = true) }) return
        viewModelScope.launch {
            store.saveYouTubeStudyConfig(current.copy(allowedChannels = current.allowedChannels + trimmed))
        }
    }

    fun removeYouTubeStudyChannel(channel: String) {
        if (uiState.value.session.isStrictLockedNow) return
        val current = uiState.value.youtubeStudyConfig
        viewModelScope.launch {
            store.saveYouTubeStudyConfig(current.copy(allowedChannels = current.allowedChannels - channel))
        }
    }

    fun toggleAdultSiteBlocking(enabled: Boolean) {
        if (uiState.value.session.isStrictLockedNow) return
        val current = uiState.value.websitePolicyConfig
        viewModelScope.launch {
            store.saveWebsitePolicyConfig(current.copy(blockAdultSites = enabled))
        }
    }

    fun toggleBrowserStudyMode(enabled: Boolean) {
        if (uiState.value.session.isStrictLockedNow) return
        val current = uiState.value.websitePolicyConfig
        viewModelScope.launch {
            store.saveWebsitePolicyConfig(current.copy(browserStudyModeEnabled = enabled))
        }
    }

    fun addBlockedDomain(domain: String) {
        val clean = domain.trim().lowercase().removePrefix("https://").removePrefix("http://").substringBefore('/')
        if (clean.isEmpty() || !clean.contains('.')) return
        val current = uiState.value.websitePolicyConfig
        if (clean in current.blockedDomains) return
        viewModelScope.launch {
            store.saveWebsitePolicyConfig(current.copy(blockedDomains = current.blockedDomains + clean))
        }
    }

    fun removeBlockedDomain(domain: String) {
        if (uiState.value.session.isStrictLockedNow) return
        val current = uiState.value.websitePolicyConfig
        viewModelScope.launch {
            store.saveWebsitePolicyConfig(current.copy(blockedDomains = current.blockedDomains - domain))
        }
    }

    fun addStudyDomain(domain: String) {
        val clean = domain.trim().lowercase().removePrefix("https://").removePrefix("http://").substringBefore('/')
        if (clean.isEmpty() || !clean.contains('.')) return
        val current = uiState.value.websitePolicyConfig
        if (clean in current.allowedStudyDomains) return
        viewModelScope.launch {
            store.saveWebsitePolicyConfig(current.copy(allowedStudyDomains = current.allowedStudyDomains + clean))
        }
    }

    fun removeStudyDomain(domain: String) {
        if (uiState.value.session.isStrictLockedNow) return
        val current = uiState.value.websitePolicyConfig
        viewModelScope.launch {
            store.saveWebsitePolicyConfig(current.copy(allowedStudyDomains = current.allowedStudyDomains - domain))
        }
    }

    fun addDailyLimitRule(appInfo: InstalledAppInfo, limitMinutes: Int) {
        if (uiState.value.session.isStrictLockedNow) return
        val current = uiState.value.ruleSnapshot
        val existing = current.rules.firstOrNull {
            it.packageName == appInfo.packageName && it.kind == RuleKind.DAILY_LIMIT
        }
        val updatedRules = if (existing != null) {
            current.rules.map {
                if (it.id == existing.id) it.copy(enabled = true, dailyLimitMinutes = limitMinutes) else it
            }
        } else {
            current.rules + Rule(
                id = "limit_${appInfo.packageName}",
                packageName = appInfo.packageName,
                appLabel = appInfo.label,
                kind = RuleKind.DAILY_LIMIT,
                scope = RuleScope.ALWAYS_ON,
                enabled = true,
                dailyLimitMinutes = limitMinutes,
            )
        }
        saveUpdatedSnapshot(current, updatedRules)
    }

    fun addSchedule(schedule: FocusSchedule) {
        val current = uiState.value.schedules
        viewModelScope.launch {
            store.saveSchedules(current + schedule)
        }
    }

    fun toggleSchedule(scheduleId: String) {
        val updated = uiState.value.schedules.map {
            if (it.id == scheduleId) it.copy(enabled = !it.enabled) else it
        }
        viewModelScope.launch { store.saveSchedules(updated) }
    }

    fun snoozeSchedule(scheduleId: String, minutes: Int = 15) {
        val untilMs = System.currentTimeMillis() + minutes * 60_000L
        val updated = uiState.value.schedules.map {
            if (it.id == scheduleId) it.copy(snoozedUntilEpochMs = untilMs) else it
        }
        viewModelScope.launch { store.saveSchedules(updated) }
    }

    fun clearSnooze(scheduleId: String) {
        val updated = uiState.value.schedules.map {
            if (it.id == scheduleId) it.copy(snoozedUntilEpochMs = null) else it
        }
        viewModelScope.launch { store.saveSchedules(updated) }
    }

    fun removeSchedule(scheduleId: String) {
        val updated = uiState.value.schedules.filterNot { it.id == scheduleId }
        viewModelScope.launch { store.saveSchedules(updated) }
    }

    fun cycleAppCategory(packageName: String) {
        val currentOverrides = uiState.value.appCategoryOverrides
        val currentCat = InsightsCalculator.classifyPackage(packageName, currentOverrides)
        val nextCat = when (currentCat) {
            AppCategory.PRODUCTIVE -> AppCategory.DISTRACTING
            AppCategory.DISTRACTING -> AppCategory.OTHER
            AppCategory.OTHER -> AppCategory.PRODUCTIVE
        }
        viewModelScope.launch {
            store.saveAppCategoryOverrides(currentOverrides + (packageName to nextCat))
        }
    }

    fun setDailyGoalMinutes(minutes: Int) {
        viewModelScope.launch {
            store.saveDailyGoalMinutes(minutes)
            DayAnchorWidgetProvider.requestUpdate(app)
        }
    }

    fun setNudgesEnabled(enabled: Boolean) {
        viewModelScope.launch {
            store.saveNudgesEnabled(enabled)
        }
    }

    fun addStudyStamp(stampCode: String, note: String) {
        val subject = uiState.value.session.subjectTag ?: "General Study"
        viewModelScope.launch(Dispatchers.IO) {
            studyStampDao.insert(
                StudyStampEntity(
                    id = UUID.randomUUID().toString(),
                    createdAtEpochMs = System.currentTimeMillis(),
                    localDateKey = todayKey,
                    subjectTag = subject,
                    stampCode = stampCode,
                    note = note.trim(),
                ),
            )
        }
    }

    fun deleteStudyStamp(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            studyStampDao.deleteById(id)
        }
    }

    fun clearFocusHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            focusHistoryDao.clearAll()
        }
    }

    fun exportBackupToUri(uri: Uri) {
        val state = uiState.value
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val backup = DayAnchorBackup(
                    schemaVersion = DayAnchorBackup.CURRENT_SCHEMA_VERSION,
                    exportedAtEpochMs = System.currentTimeMillis(),
                    ruleSnapshot = state.ruleSnapshot,
                    schedules = state.schedules,
                    pomodoroConfig = state.pomodoroConfig,
                    subjects = state.subjects,
                    dailyGoalMinutes = state.dailyGoalMinutes,
                    appearancePrefs = state.appearancePrefs,
                    youtubeStudyConfig = state.youtubeStudyConfig,
                    websitePolicyConfig = state.websitePolicyConfig,
                    appCategoryOverrides = state.appCategoryOverrides,
                    focusHistory = state.focusHistory.map {
                        BackupHistoryItem(
                            id = it.id,
                            completedAtEpochMs = it.completedAtEpochMs,
                            localDateKey = it.localDateKey,
                            subjectTag = it.subjectTag,
                            mode = it.mode,
                            durationSec = it.durationSec,
                            completedNormally = it.completedNormally,
                        )
                    },
                )
                val jsonText = BackupSerializer.encode(backup)
                app.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(jsonText.toByteArray(Charsets.UTF_8))
                } ?: error("Unable to open destination file")
            }.onSuccess {
                backupStatusMessage.value = "Backup exported successfully."
            }.onFailure { err ->
                backupStatusMessage.value = "Export failed: ${err.message}"
            }
        }
    }

    fun importBackupFromUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val raw = app.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Unable to read backup file")
                val backup = BackupSerializer.decode(raw).getOrThrow()
                store.saveRuleSnapshot(backup.ruleSnapshot)
                store.saveSchedules(backup.schedules)
                store.savePomodoroConfig(backup.pomodoroConfig)
                if (backup.subjects.isNotEmpty()) store.saveSubjects(backup.subjects)
                store.saveDailyGoalMinutes(backup.dailyGoalMinutes)
                store.saveAppearancePrefs(backup.appearancePrefs)
                store.saveYouTubeStudyConfig(backup.youtubeStudyConfig)
                store.saveWebsitePolicyConfig(backup.websitePolicyConfig)
                store.saveAppCategoryOverrides(backup.appCategoryOverrides)
                focusHistoryDao.insertAll(
                    backup.focusHistory.map {
                        FocusHistoryEntity(
                            id = it.id,
                            completedAtEpochMs = it.completedAtEpochMs,
                            localDateKey = it.localDateKey,
                            subjectTag = it.subjectTag,
                            mode = it.mode,
                            durationSec = it.durationSec,
                            completedNormally = it.completedNormally,
                        )
                    },
                )
            }.onSuccess {
                backupStatusMessage.value = "Backup restored successfully."
            }.onFailure { err ->
                backupStatusMessage.value = "Import failed: ${err.message}"
            }
        }
    }

    fun joinOrSyncGroup(config: FocusGroupConfig) {
        viewModelScope.launch {
            store.saveFocusGroupConfig(config)
            groupStatusState.value = groupStatusState.value.first to "Syncing..."
            val state = uiState.value
            val result = groupClient.syncAndFetchRoom(
                config = config,
                focusedMinutesToday = state.todayFocusedSeconds / 60,
                streakDays = state.streakDays,
            )
            result.onSuccess { room ->
                groupStatusState.value = room to "Synced with ${room.roomName}"
            }.onFailure { err ->
                groupStatusState.value = null to "Sync error: ${err.message}"
            }
        }
    }

    fun leaveGroup() {
        viewModelScope.launch {
            store.saveFocusGroupConfig(FocusGroupConfig())
            groupStatusState.value = null to "Left room (solo local mode active)"
        }
    }

    fun completeOnboarding(profile: OnboardingProfile) {
        viewModelScope.launch {
            store.saveOnboardingProfile(profile.copy(completed = true))
            store.saveDailyGoalMinutes(profile.dailyGoalMinutes)
            if (profile.createStarterSchedule && uiState.value.schedules.isEmpty()) {
                store.saveSchedules(
                    listOf(
                        FocusSchedule(
                            id = "starter_weekday",
                            label = profile.examName ?: "Weekday Study",
                            daysOfWeek = setOf(1, 2, 3, 4, 5),
                            startMinutesOfDay = 9 * 60,
                            endMinutesOfDay = 11 * 60,
                            enabled = true,
                        ),
                    ),
                )
            }
        }
    }

    fun skipOnboardingExamFree() {
        viewModelScope.launch {
            store.saveOnboardingProfile(
                uiState.value.onboardingProfile.copy(
                    completed = true,
                    examName = null,
                    examYear = null,
                ),
            )
        }
    }

    fun reopenOnboarding() {
        viewModelScope.launch {
            store.saveOnboardingProfile(uiState.value.onboardingProfile.copy(completed = false))
        }
    }

    fun addCustomSubject(rawName: String) {
        val trimmed = rawName.trim()
        if (trimmed.isEmpty()) return
        val current = uiState.value.subjects
        if (current.any { it.equals(trimmed, ignoreCase = true) }) {
            selectedSubject.value = current.first { it.equals(trimmed, ignoreCase = true) }
            return
        }
        viewModelScope.launch {
            store.saveSubjects(current + trimmed)
            selectedSubject.value = trimmed
        }
    }

    fun startFocusSession() {
        val now = System.currentTimeMillis()
        val mono = SystemClock.elapsedRealtime()
        val id = UUID.randomUUID().toString()
        val subject = selectedSubject.value
        val strict = strictModeSelected.value

        val newSession = when (selectedMode.value) {
            FocusMode.COUNTDOWN -> FocusTimerEngine.startCountdown(
                id = id,
                subject = subject,
                durationMinutes = selectedDurationMinutes.value,
                strictMode = strict,
                nowEpochMs = now,
                monotonicNowMs = mono,
            )
            FocusMode.STOPWATCH -> FocusTimerEngine.startStopwatch(
                id = id,
                subject = subject,
                strictMode = strict,
                nowEpochMs = now,
                monotonicNowMs = mono,
            )
            FocusMode.POMODORO -> FocusTimerEngine.startPomodoro(
                id = id,
                subject = subject,
                config = uiState.value.pomodoroConfig,
                strictMode = strict,
                nowEpochMs = now,
                monotonicNowMs = mono,
            )
        }

        viewModelScope.launch {
            store.saveFocusSession(newSession)
            notificationManager.updateOngoingTimer(newSession)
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
            val updated = current.copy(state = nextState)
            store.saveFocusSession(updated)
            notificationManager.updateOngoingTimer(updated)
            if (nextState == FocusSessionState.RUNNING) {
                startTicker()
            } else {
                tickerJob?.cancel()
            }
        }
    }

    fun finishOrCancelSession(completed: Boolean) {
        val current = uiState.value.session
        // Strict Mode prevents normal early cancel; emergency exit uses emergencyExitSession().
        if (!completed && current.isStrictLockedNow) return
        endSessionInternal(current = current, completedNormally = completed)
    }

    fun emergencyExitSession() {
        val current = uiState.value.session
        endSessionInternal(current = current, completedNormally = false)
    }

    private fun endSessionInternal(current: FocusSession, completedNormally: Boolean) {
        tickerJob?.cancel()
        notificationManager.cancelOngoingTimer()
        val nextState = if (completedNormally) FocusSessionState.COMPLETED else FocusSessionState.INTERRUPTED
        viewModelScope.launch {
            store.saveFocusSession(current.copy(state = nextState, strictEndEpochMs = null))
            if (current.elapsedSec >= 10) {
                recordFocusHistory(current, current.elapsedSec, completedNormally)
            }
        }
    }

    fun resetToIdle() {
        tickerJob?.cancel()
        viewModelScope.launch {
            store.saveFocusSession(
                LocalStateStore.defaultFocusSession().copy(
                    mode = selectedMode.value,
                    subjectTag = selectedSubject.value,
                    plannedDurationSec = selectedDurationMinutes.value * 60,
                ),
            )
        }
    }

    fun toggleRule(ruleId: String) {
        if (uiState.value.session.isStrictLockedNow) return
        val current = uiState.value.ruleSnapshot
        val updatedRules = current.rules.map { rule ->
            if (rule.id == ruleId) rule.copy(enabled = !rule.enabled) else rule
        }
        saveUpdatedSnapshot(current, updatedRules)
    }

    fun cycleRuleScope(ruleId: String) {
        if (uiState.value.session.isStrictLockedNow) return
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
        if (uiState.value.session.isStrictLockedNow) return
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
        if (uiState.value.session.isStrictLockedNow) return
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
                val (nextSession, didCompleteFocus) = FocusTimerEngine.tickOneSecond(
                    session = current,
                    nowEpochMs = System.currentTimeMillis(),
                )
                store.saveFocusSession(nextSession)
                notificationManager.updateOngoingTimer(nextSession)
                if (didCompleteFocus) {
                    val completedDur = if (current.mode == FocusMode.POMODORO) {
                        current.pomodoroConfig.focusMinutes * 60
                    } else {
                        current.plannedDurationSec
                    }
                    recordFocusHistory(current, completedDur, completedNormally = true)
                    notificationManager.notifyPhaseCompleted(
                        title = if (current.mode == FocusMode.POMODORO) "Focus round complete" else "Focus complete",
                        body = if (current.mode == FocusMode.POMODORO) {
                            "Time for a ${nextSession.plannedDurationSec / 60}m break."
                        } else {
                            "Saved ${completedDur / 60}m of ${current.subjectTag ?: "Study"}."
                        },
                    )
                }
                if (nextSession.state != FocusSessionState.RUNNING) {
                    notificationManager.cancelOngoingTimer()
                    break
                }
            }
        }
    }

    private fun recordFocusHistory(
        session: FocusSession,
        durationSec: Int,
        completedNormally: Boolean,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            focusHistoryDao.insert(
                FocusHistoryEntity(
                    id = UUID.randomUUID().toString(),
                    completedAtEpochMs = System.currentTimeMillis(),
                    localDateKey = todayKey,
                    subjectTag = session.subjectTag ?: "General Study",
                    mode = session.mode.name,
                    durationSec = durationSec,
                    completedNormally = completedNormally,
                ),
            )
            DayAnchorWidgetProvider.requestUpdate(app)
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

    private data class TimerSelections(
        val mode: FocusMode,
        val durationMinutes: Int,
        val subject: String,
        val strictMode: Boolean,
        val pomodoroConfig: PomodoroConfig,
    )

    private data class StudyWebSchedState(
        val ytStudy: YouTubeStudyConfig,
        val webPolicy: WebsitePolicyConfig,
        val schedules: List<FocusSchedule>,
        val categoryOverrides: Map<String, AppCategory>,
        val focusGroupConfig: FocusGroupConfig,
    )

    private data class ExtraUiState(
        val backupMessage: String?,
        val groupPair: Pair<RoomLeaderboardResponse?, String?>,
        val onboarding: OnboardingProfile,
        val nudgesEnabled: Boolean,
        val stamps: List<StudyStampEntity>,
    )

    private data class ProgressData(
        val subjects: List<String>,
        val dailyGoalMinutes: Int,
        val todayFocusedSeconds: Int,
        val history: List<FocusHistoryEntity>,
        val appearancePrefs: StudyAppearancePrefs,
        val youtubeStudyConfig: YouTubeStudyConfig,
        val websitePolicyConfig: WebsitePolicyConfig,
        val schedules: List<FocusSchedule>,
        val categoryOverrides: Map<String, AppCategory>,
        val focusGroupConfig: FocusGroupConfig,
        val backupStatusMessage: String?,
        val groupRoom: RoomLeaderboardResponse?,
        val groupStatusMessage: String?,
        val onboardingProfile: OnboardingProfile,
        val nudgesEnabled: Boolean,
        val studyStamps: List<StudyStampEntity>,
    )
}
