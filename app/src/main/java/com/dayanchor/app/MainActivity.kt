package com.dayanchor.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.dayanchor.app.ui.MainViewModel
import com.dayanchor.app.ui.screens.ActiveFocusScreen
import com.dayanchor.app.ui.screens.OnboardingScreen
import com.dayanchor.app.ui.screens.PlanScreen
import com.dayanchor.app.ui.screens.ProgressScreen
import com.dayanchor.app.ui.screens.ProtectionScreen
import com.dayanchor.app.ui.screens.TodayScreen
import com.dayanchor.app.ui.theme.DayAnchorTheme

private enum class TopDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
) {
    TODAY("today", "Today", Icons.Outlined.Home),
    PROTECTION("protection", "Protection", Icons.Outlined.Shield),
    PLAN("plan", "Plan", Icons.Outlined.CalendarMonth),
    PROGRESS("progress", "Progress", Icons.Outlined.Insights),
}

private const val ROUTE_ACTIVE_FOCUS = "active_focus"

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            DayAnchorTheme(themeId = uiState.appearancePrefs.themeId) {
                DayAnchorRoot(
                    viewModel = viewModel,
                    onOpenAccessibilitySettings = {
                        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    },
                    onOpenUsageAccessSettings = {
                        startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                    },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshProtectionHealth()
    }
}

@Composable
private fun DayAnchorRoot(
    viewModel: MainViewModel,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenUsageAccessSettings: () -> Unit,
) {
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    var showThemeSoundSheet by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf(false)
    }
    var showSettingsSheet by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf(false)
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) viewModel.exportBackupToUri(uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.importBackupFromUri(uri)
    }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ -> }

    val context = androidx.compose.ui.platform.LocalContext.current

    if (!uiState.onboardingProfile.completed) {
        OnboardingScreen(
            initialProfile = uiState.onboardingProfile,
            onComplete = viewModel::completeOnboarding,
            onSkipExamFree = viewModel::skipOnboardingExamFree,
        )
        return
    }

    Scaffold(
        bottomBar = {
            if (currentRoute != ROUTE_ACTIVE_FOCUS) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                ) {
                    TopDestination.entries.forEach { dest ->
                        NavigationBarItem(
                            selected = currentRoute == dest.route,
                            onClick = {
                                navController.navigate(dest.route) {
                                    popUpTo(TopDestination.TODAY.route) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(dest.icon, contentDescription = dest.label) },
                            label = { Text(dest.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TopDestination.TODAY.route,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(TopDestination.TODAY.route) {
                TodayScreen(
                    uiState = uiState,
                    onSelectMode = viewModel::selectMode,
                    onSelectDuration = viewModel::selectDuration,
                    onSelectSubject = viewModel::selectSubject,
                    onAddCustomSubject = viewModel::addCustomSubject,
                    onUpdatePomodoroConfig = viewModel::updatePomodoroConfig,
                    onToggleStrictMode = viewModel::setStrictModeSelected,
                    onStartFocus = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS,
                            ) != PackageManager.PERMISSION_GRANTED
                        ) {
                            notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        viewModel.startFocusSession()
                        navController.navigate(ROUTE_ACTIVE_FOCUS)
                    },
                    onOpenActiveFocus = { navController.navigate(ROUTE_ACTIVE_FOCUS) },
                    onOpenProtection = { navController.navigate(TopDestination.PROTECTION.route) },
                    onOpenThemeAndSound = { showThemeSoundSheet = true },
                    onOpenSettingsAndGroups = { showSettingsSheet = true },
                    onMuteNudges = { viewModel.setNudgesEnabled(false) },
                )
            }
            composable(ROUTE_ACTIVE_FOCUS) {
                ActiveFocusScreen(
                    uiState = uiState,
                    onPauseOrResume = viewModel::pauseOrResumeSession,
                    onFinish = { viewModel.finishOrCancelSession(completed = true) },
                    onCancel = { viewModel.finishOrCancelSession(completed = false) },
                    onEmergencyExit = viewModel::emergencyExitSession,
                    onOpenThemeAndSound = { showThemeSoundSheet = true },
                    onAddStudyStamp = viewModel::addStudyStamp,
                    onDoneBackToToday = {
                        viewModel.resetToIdle()
                        navController.popBackStack(TopDestination.TODAY.route, inclusive = false)
                    },
                )
            }
            composable(TopDestination.PROTECTION.route) {
                ProtectionScreen(
                    uiState = uiState,
                    onToggleRule = viewModel::toggleRule,
                    onCycleScope = viewModel::cycleRuleScope,
                    onAddWholeAppRule = viewModel::addWholeAppRule,
                    onRemoveRule = viewModel::removeRule,
                    onClearBlockHistory = viewModel::clearBlockHistory,
                    onAddDailyLimitRule = viewModel::addDailyLimitRule,
                    onToggleYouTubeStudyMode = viewModel::toggleYouTubeStudyMode,
                    onAddYouTubeChannel = viewModel::addYouTubeStudyChannel,
                    onRemoveYouTubeChannel = viewModel::removeYouTubeStudyChannel,
                    onToggleAdultSiteBlocking = viewModel::toggleAdultSiteBlocking,
                    onToggleBrowserStudyMode = viewModel::toggleBrowserStudyMode,
                    onAddBlockedDomain = viewModel::addBlockedDomain,
                    onRemoveBlockedDomain = viewModel::removeBlockedDomain,
                    onAddStudyDomain = viewModel::addStudyDomain,
                    onRemoveStudyDomain = viewModel::removeStudyDomain,
                    onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                    onOpenUsageAccessSettings = onOpenUsageAccessSettings,
                )
            }
            composable(TopDestination.PLAN.route) {
                PlanScreen(
                    uiState = uiState,
                    onAddSchedule = viewModel::addSchedule,
                    onToggleSchedule = viewModel::toggleSchedule,
                    onSnoozeSchedule = { id -> viewModel.snoozeSchedule(id, 15) },
                    onClearSnooze = viewModel::clearSnooze,
                    onRemoveSchedule = viewModel::removeSchedule,
                )
            }
            composable(TopDestination.PROGRESS.route) {
                ProgressScreen(
                    uiState = uiState,
                    onCycleAppCategory = viewModel::cycleAppCategory,
                    onDeleteStudyStamp = viewModel::deleteStudyStamp,
                    onOpenUsageAccessSettings = onOpenUsageAccessSettings,
                )
            }
        }
    }

    if (showThemeSoundSheet) {
        com.dayanchor.app.ui.screens.ThemeAndSoundSheet(
            prefs = uiState.appearancePrefs,
            onSelectTheme = viewModel::selectTheme,
            onSelectSound = viewModel::selectSound,
            onVolumeChange = viewModel::setSoundVolume,
            onToggleMute = viewModel::toggleSoundMute,
            onDismiss = { showThemeSoundSheet = false },
        )
    }

    if (showSettingsSheet) {
        com.dayanchor.app.ui.screens.SettingsAndGroupsSheet(
            uiState = uiState,
            backupStatusMessage = uiState.backupStatusMessage,
            groupRoom = uiState.groupRoom,
            groupStatusMessage = uiState.groupStatusMessage,
            onSetDailyGoal = viewModel::setDailyGoalMinutes,
            onSetNudgesEnabled = viewModel::setNudgesEnabled,
            onExportBackup = { exportLauncher.launch("dayanchor-backup.json") },
            onImportBackup = { importLauncher.launch(arrayOf("application/json", "*/*")) },
            onJoinOrSyncGroup = viewModel::joinOrSyncGroup,
            onLeaveGroup = viewModel::leaveGroup,
            onClearFocusHistory = viewModel::clearFocusHistory,
            onClearBlockHistory = viewModel::clearBlockHistory,
            onReopenOnboarding = viewModel::reopenOnboarding,
            onDismiss = { showSettingsSheet = false },
        )
    }
}

