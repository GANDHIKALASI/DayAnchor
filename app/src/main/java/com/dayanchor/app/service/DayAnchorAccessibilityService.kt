package com.dayanchor.app.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import com.dayanchor.app.DayAnchorApp
import com.dayanchor.app.data.local.BlockEventEntity
import com.dayanchor.app.data.local.UsageQuotaRepository
import com.dayanchor.app.domain.policy.AppliedPolicy
import com.dayanchor.app.domain.policy.FocusSchedule
import com.dayanchor.app.domain.policy.FocusSessionState
import com.dayanchor.app.domain.policy.ForegroundContext
import com.dayanchor.app.domain.policy.PermitOrBlock
import com.dayanchor.app.domain.policy.PolicyEvaluator
import com.dayanchor.app.domain.policy.ProtectionRuntime
import com.dayanchor.app.domain.policy.RuleKind
import com.dayanchor.app.domain.policy.RuleSnapshot
import com.dayanchor.app.domain.policy.ScheduleEvaluator
import com.dayanchor.app.domain.policy.WebsiteDecision
import com.dayanchor.app.domain.policy.WebsitePolicyConfig
import com.dayanchor.app.domain.policy.WebsitePolicyEvaluator
import com.dayanchor.app.domain.policy.YouTubeStudyConfig
import com.dayanchor.app.domain.policy.YouTubeStudyEvaluator
import com.dayanchor.app.service.adapters.AccessibilityViewerDetector
import com.dayanchor.app.service.adapters.FacebookReelsAdapter
import com.dayanchor.app.service.adapters.InstagramViewerAdapter
import com.dayanchor.app.service.adapters.SnapchatSpotlightAdapter
import com.dayanchor.app.service.adapters.YouTubeViewerAdapter
import com.dayanchor.app.service.adapters.collectUiNodeSnapshots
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
    private val adapters: Map<String, AccessibilityViewerDetector> = listOf(
        InstagramViewerAdapter(),
        YouTubeViewerAdapter(),
        FacebookReelsAdapter(),
        SnapchatSpotlightAdapter(),
    ).associateBy { it.packageName }

    @Volatile
    private var currentSnapshot: RuleSnapshot? = null

    @Volatile
    private var remainingFocusSeconds: Int? = null

    @Volatile
    private var youtubeStudyConfig: YouTubeStudyConfig = YouTubeStudyConfig()

    @Volatile
    private var websitePolicyConfig: WebsitePolicyConfig = WebsitePolicyConfig()

    @Volatile
    private var activeSchedules: List<FocusSchedule> = emptyList()

    private lateinit var usageQuotaRepo: UsageQuotaRepository
    private var lastUsageRefreshMs: Long = 0L
    @Volatile
    private var cachedUsageMinutes: Map<String, Int> = emptyMap()

    private val lastShieldAtMsByPackage = ConcurrentHashMap<String, Long>()
    private val lastCloseViewerAtMsByPackage = ConcurrentHashMap<String, Long>()

    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.i(TAG, "onServiceConnected instance=${System.identityHashCode(this)}")
        ProtectionRuntime.onServiceConnected(this)
        usageQuotaRepo = UsageQuotaRepository(this)

        val app = application as DayAnchorApp
        serviceScope.launch {
            combine(
                app.stateStore.ruleSnapshot,
                app.stateStore.focusSession,
                app.stateStore.youtubeStudyConfig,
                app.stateStore.websitePolicyConfig,
                app.stateStore.schedules,
            ) { snapshot, session, ytStudy, webPolicy, schedules ->
                youtubeStudyConfig = ytStudy
                websitePolicyConfig = webPolicy
                activeSchedules = schedules
                val focusActive = session.isFocusProtectionActive
                val scheduleActive = ScheduleEvaluator.findActiveSchedule(
                    schedules = schedules,
                    nowEpochMs = System.currentTimeMillis(),
                ) != null
                val remaining = if (focusActive && session.plannedDurationSec > 0) {
                    (session.plannedDurationSec - session.elapsedSec).coerceAtLeast(0)
                } else {
                    null
                }
                snapshot.copy(
                    activeFocusActive = focusActive,
                    activeScheduleActive = scheduleActive,
                    strictModeActive = session.isStrictLockedNow,
                ) to remaining
            }.collect { (effectiveSnapshot, remaining) ->
                currentSnapshot = effectiveSnapshot
                remainingFocusSeconds = remaining
                Log.i(TAG, "policyApplied rev=${effectiveSnapshot.revision} focusActive=${effectiveSnapshot.activeFocusActive} rules=${effectiveSnapshot.rules.count { it.enabled }}")
                ProtectionRuntime.onPolicyApplied(
                    this@DayAnchorAccessibilityService,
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
            eventType != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED &&
            eventType != AccessibilityEvent.TYPE_VIEW_SCROLLED
        ) {
            return
        }

        val packageName = event.packageName?.toString()?.trim().orEmpty()
        if (packageName.isEmpty() || packageName in PolicyEvaluator.EXEMPT_PACKAGES) {
            return
        }

        val baseSnapshot = currentSnapshot ?: return
        val nowMs = System.currentTimeMillis()
        val scheduleActiveNow = ScheduleEvaluator.findActiveSchedule(activeSchedules, nowMs) != null
        val hasQuotaRule = baseSnapshot.rules.any { it.enabled && it.kind == RuleKind.DAILY_LIMIT }
        if (hasQuotaRule && nowMs - lastUsageRefreshMs > 30_000L && ::usageQuotaRepo.isInitialized) {
            lastUsageRefreshMs = nowMs
            cachedUsageMinutes = usageQuotaRepo.getTodayUsageMinutesByPackage(nowMs)
        }
        val snapshot = baseSnapshot.copy(
            activeScheduleActive = scheduleActiveNow,
            dailyUsageMinutesByPackage = cachedUsageMinutes,
        )

        // B08: Check all visible application windows (covers split-screen / floating windows),
        // falling back to the event package + rootInActiveWindow when windows() is empty.
        val visibleAppWindows = windows
            ?.asSequence()
            ?.filter { it.type == android.view.accessibility.AccessibilityWindowInfo.TYPE_APPLICATION }
            ?.mapNotNull { window ->
                val root = window.root
                val pkg = root?.packageName?.toString()?.trim().orEmpty()
                if (pkg.isEmpty() || pkg in PolicyEvaluator.EXEMPT_PACKAGES) null else pkg to root
            }
            ?.distinctBy { it.first }
            ?.toList()
            ?.ifEmpty { null }
            ?: listOf(packageName to rootInActiveWindow)

        for ((pkg, windowRoot) in visibleAppWindows) {
            val context = buildForegroundContext(pkg, windowRoot ?: rootInActiveWindow, snapshot, nowMs)
            when (val decision = evaluator.evaluate(snapshot, context, nowMs)) {
                is PermitOrBlock.BlockWholeApp -> {
                    Log.i(TAG, "BlockWholeApp pkg=$pkg reason=${decision.reasonCode}")
                    handleWholeAppBlock(snapshot, decision, nowMs)
                    return
                }
                is PermitOrBlock.CloseViewer -> {
                    handleCloseViewer(decision, visibleAppWindows.map { it.first }, nowMs)
                    return
                }
                is PermitOrBlock.Permit -> {
                    if (pkg == packageName) {
                        evaluateStudyAndWebsitePolicies(pkg, windowRoot ?: rootInActiveWindow, nowMs)
                    }
                }
            }
        }
    }

    private fun evaluateStudyAndWebsitePolicies(
        packageName: String,
        windowRoot: android.view.accessibility.AccessibilityNodeInfo?,
        nowMs: Long,
    ) {
        val root = windowRoot ?: rootInActiveWindow ?: return
        if (root.packageName?.toString() != packageName) return

        if (packageName in SUPPORTED_BROWSER_PACKAGES) {
            val webCfg = websitePolicyConfig
            val hasActiveWebPolicy = webCfg.blockAdultSites ||
                webCfg.blockedDomains.isNotEmpty() ||
                webCfg.browserStudyModeEnabled
            if (!hasActiveWebPolicy) return

            val urlText = extractBrowserUrlText(root) ?: return
            when (val webDecision = WebsitePolicyEvaluator.evaluate(webCfg, urlText)) {
                is WebsiteDecision.Block -> {
                    launchShield(
                        packageName = packageName,
                        appLabel = webDecision.domain,
                        reasonCode = webDecision.reasonCode,
                        nowMs = nowMs,
                    )
                }
                WebsiteDecision.Permit -> Unit
            }
            return
        }

        if (packageName == YouTubeViewerAdapter.PACKAGE_NAME && youtubeStudyConfig.enabled) {
            val watchNodes = root.findAccessibilityNodeInfosByViewId("com.google.android.youtube:id/watch_player")
            val watchingVideo = watchNodes?.any { it.isVisibleToUser } == true
            if (watchingVideo) {
                val channelName = extractYouTubeChannelName(root)
                if (channelName != null && !YouTubeStudyEvaluator.isChannelAllowed(youtubeStudyConfig, channelName)) {
                    launchShield(
                        packageName = packageName,
                        appLabel = channelName,
                        reasonCode = "YOUTUBE_STUDY_CHANNEL_BLOCKED",
                        nowMs = nowMs,
                    )
                }
            }
        }
    }

    private fun extractBrowserUrlText(root: android.view.accessibility.AccessibilityNodeInfo): String? {
        for (urlBarId in BROWSER_URL_BAR_IDS) {
            val nodes = root.findAccessibilityNodeInfosByViewId(urlBarId) ?: continue
            val node = nodes.firstOrNull { it.isVisibleToUser && !it.isFocused } ?: continue
            val text = node.text?.toString()?.trim()
            if (!text.isNullOrEmpty()) return text
        }
        return null
    }

    private fun extractYouTubeChannelName(root: android.view.accessibility.AccessibilityNodeInfo): String? {
        for (id in YOUTUBE_CHANNEL_IDS) {
            val nodes = root.findAccessibilityNodeInfosByViewId(id) ?: continue
            val text = nodes.firstOrNull { it.isVisibleToUser }?.text?.toString()?.trim()
            if (!text.isNullOrEmpty()) return text
        }
        return null
    }

    private fun launchShield(
        packageName: String,
        appLabel: String,
        reasonCode: String,
        nowMs: Long,
    ) {
        val lastAt = lastShieldAtMsByPackage[packageName] ?: 0L
        if (nowMs - lastAt < SHIELD_COOLDOWN_MS) return
        lastShieldAtMsByPackage[packageName] = nowMs

        val app = application as DayAnchorApp
        serviceScope.launch(Dispatchers.IO) {
            app.database.blockEventDao().insert(
                BlockEventEntity(
                    id = UUID.randomUUID().toString(),
                    timestampEpochMs = nowMs,
                    packageName = packageName,
                    ruleKind = "STUDY_OR_WEB",
                    outcome = "SHIELD_SHOWN",
                    reasonCode = reasonCode,
                ),
            )
        }

        val shieldIntent = Intent(this, BlockedShieldActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP,
            )
            putExtra(BlockedShieldActivity.EXTRA_PACKAGE_NAME, packageName)
            putExtra(BlockedShieldActivity.EXTRA_APP_LABEL, appLabel)
            putExtra(BlockedShieldActivity.EXTRA_REASON_CODE, reasonCode)
            remainingFocusSeconds?.let {
                putExtra(BlockedShieldActivity.EXTRA_REMAINING_SECONDS, it)
            }
        }
        startActivity(shieldIntent)
    }

    private fun buildForegroundContext(
        packageName: String,
        windowRoot: android.view.accessibility.AccessibilityNodeInfo?,
        snapshot: RuleSnapshot,
        nowMs: Long,
    ): ForegroundContext {
        val adapter = adapters[packageName]
        val hasSelectiveRule = snapshot.rules.any {
            it.enabled && it.packageName == packageName && it.kind == RuleKind.SELECTIVE_VIEWER
        }
        if (adapter != null && hasSelectiveRule) {
            val root = windowRoot ?: rootInActiveWindow
            if (root != null && root.packageName?.toString() == packageName) {
                val metrics = resources.displayMetrics
                val nodes = collectUiNodeSnapshots(root, adapter.targetViewIds)
                val detected = adapter.detect(
                    nodes = nodes,
                    screenWidth = metrics.widthPixels,
                    screenHeight = metrics.heightPixels,
                    appVersionName = null,
                    nowMs = nowMs,
                )
                if (detected != null) return detected
            }
        }

        return ForegroundContext(
            packageName = packageName,
            viewerId = null,
            confidence = 0f,
            isVisibleInForeground = true,
            eventTimestampMs = nowMs,
        )
    }

    private fun handleCloseViewer(
        decision: PermitOrBlock.CloseViewer,
        visiblePackages: List<String>,
        nowMs: Long,
    ) {
        val lastAt = lastCloseViewerAtMsByPackage[decision.packageName] ?: 0L
        if (nowMs - lastAt < CLOSE_VIEWER_COOLDOWN_MS) return

        // Re-verify active or visible window package right before acting so stale events never fire Back.
        val activePkg = rootInActiveWindow?.packageName?.toString()
        if (activePkg != decision.packageName && decision.packageName !in visiblePackages) return

        lastCloseViewerAtMsByPackage[decision.packageName] = nowMs
        Log.i(TAG, "CloseViewer pkg=${decision.packageName} viewer=${decision.viewerId}")
        val backSent = performGlobalAction(GLOBAL_ACTION_BACK)
        if (!backSent) return

        val app = application as DayAnchorApp
        serviceScope.launch(Dispatchers.IO) {
            app.database.blockEventDao().insert(
                BlockEventEntity(
                    id = UUID.randomUUID().toString(),
                    timestampEpochMs = nowMs,
                    packageName = decision.packageName,
                    ruleKind = RuleKind.SELECTIVE_VIEWER.name,
                    outcome = "VIEWER_CLOSED",
                    reasonCode = decision.viewerId,
                ),
            )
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
        ProtectionRuntime.onServiceDisconnected(this)
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        ProtectionRuntime.onServiceDisconnected(this)
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "DayAnchorA11y"
        private const val SHIELD_COOLDOWN_MS = 800L
        private const val CLOSE_VIEWER_COOLDOWN_MS = 650L

        val SUPPORTED_BROWSER_PACKAGES = setOf(
            "com.android.chrome",
            "com.brave.browser",
            "org.mozilla.firefox",
            "com.sec.android.app.sbrowser",
            "com.microsoft.emmx",
            "com.opera.browser",
        )

        val BROWSER_URL_BAR_IDS = listOf(
            "com.android.chrome:id/url_bar",
            "com.brave.browser:id/url_bar",
            "org.mozilla.firefox:id/mozac_browser_toolbar_url_view",
            "com.sec.android.app.sbrowser:id/location_bar_edit_text",
            "com.microsoft.emmx:id/url_bar",
            "com.opera.browser:id/url_field",
        )

        val YOUTUBE_CHANNEL_IDS = listOf(
            "com.google.android.youtube:id/channel_name",
            "com.google.android.youtube:id/owner_text",
        )
    }
}
