package com.dayanchor.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Anchor
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.dayanchor.app.domain.policy.FocusMode
import com.dayanchor.app.domain.policy.FocusSessionState
import com.dayanchor.app.domain.policy.PomodoroConfig
import com.dayanchor.app.domain.policy.ProtectionStatus
import com.dayanchor.app.ui.DayAnchorUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodayScreen(
    uiState: DayAnchorUiState,
    onSelectMode: (FocusMode) -> Unit,
    onSelectDuration: (Int) -> Unit,
    onSelectSubject: (String) -> Unit,
    onAddCustomSubject: (String) -> Unit,
    onUpdatePomodoroConfig: (PomodoroConfig) -> Unit,
    onToggleStrictMode: (Boolean) -> Unit,
    onStartFocus: () -> Unit,
    onOpenActiveFocus: () -> Unit,
    onOpenProtection: () -> Unit,
    onOpenThemeAndSound: () -> Unit,
    onOpenSettingsAndGroups: () -> Unit,
    onMuteNudges: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val durations = listOf(15, 25, 45, 60)
    val sessionRunning = uiState.session.state == FocusSessionState.RUNNING ||
        uiState.session.state == FocusSessionState.PAUSED

    var showAddSubjectDialog by remember { mutableStateOf(false) }
    var showPomodoroDialog by remember { mutableStateOf(false) }

    val focusedMinutesToday = uiState.todayFocusedSeconds / 60
    val goalProgress = if (uiState.dailyGoalMinutes > 0) {
        (focusedMinutesToday.toFloat() / uiState.dailyGoalMinutes.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = "Today",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Stay anchored to your study plan",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                AssistChip(
                    onClick = onOpenThemeAndSound,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.MusicNote,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    label = {
                        val soundLabel = uiState.appearancePrefs.soundId.displayName
                        Text("${uiState.appearancePrefs.themeId.displayName} · $soundLabel")
                    },
                )
                IconButton(onClick = onOpenSettingsAndGroups) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Settings and Focus Groups",
                    )
                }
            }
        }

        // Primary focus launch card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(
                width = if (sessionRunning) 1.5.dp else 1.dp,
                color = if (sessionRunning) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.outline
                },
            ),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (sessionRunning) "Session in progress" else "Ready to focus",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (sessionRunning) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                    ) {
                        Text(
                            text = if (sessionRunning) "LIVE" else "${uiState.selectedDurationMinutes}m",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (sessionRunning) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
                Text(
                    text = if (sessionRunning) {
                        "Subject: ${uiState.session.subjectTag ?: "General Study"} · ${uiState.session.mode.name.lowercase()}"
                    } else {
                        "Choose a timer mode, subject, and optional Strict Mode."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (!sessionRunning) {
                    // Mode selector (Countdown / Pomodoro / Stopwatch)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FocusMode.entries.forEach { mode ->
                            FilterChip(
                                selected = uiState.selectedMode == mode,
                                onClick = { onSelectMode(mode) },
                                label = {
                                    Text(
                                        when (mode) {
                                            FocusMode.COUNTDOWN -> "Countdown"
                                            FocusMode.POMODORO -> "Pomodoro"
                                            FocusMode.STOPWATCH -> "Stopwatch"
                                        },
                                    )
                                },
                            )
                        }
                    }

                    when (uiState.selectedMode) {
                        FocusMode.COUNTDOWN -> {
                            Text(
                                text = "Duration",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                durations.forEach { mins ->
                                    FilterChip(
                                        selected = uiState.selectedDurationMinutes == mins,
                                        onClick = { onSelectDuration(mins) },
                                        label = { Text("${mins}m") },
                                    )
                                }
                            }
                        }
                        FocusMode.POMODORO -> {
                            val cfg = uiState.pomodoroConfig
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "${cfg.focusMinutes}m focus · ${cfg.shortBreakMinutes}m break · ${cfg.roundsBeforeLongBreak} rounds",
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(onClick = { showPomodoroDialog = true }) {
                                        Text("Edit")
                                    }
                                }
                            }
                        }
                        FocusMode.STOPWATCH -> {
                            Text(
                                text = "Counts up from 00:00 and saves your elapsed study time when finished.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Text(
                        text = "Subject",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        uiState.subjects.forEach { subject ->
                            FilterChip(
                                selected = uiState.selectedSubject == subject,
                                onClick = { onSelectSubject(subject) },
                                label = { Text(subject) },
                            )
                        }
                        AssistChip(
                            onClick = { showAddSubjectDialog = true },
                            leadingIcon = {
                                Icon(
                                    Icons.Outlined.Add,
                                    contentDescription = "Add subject",
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            label = { Text("Add") },
                        )
                    }

                    // Strict Mode option right next to Start (B07)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Strict Mode",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = "Locks early exit and rule edits until your focus round ends. Emergency exit stays available.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = uiState.strictModeSelected,
                                onCheckedChange = onToggleStrictMode,
                                modifier = Modifier.semantics {
                                    contentDescription = "Toggle Strict Mode for next session"
                                },
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = if (sessionRunning) onOpenActiveFocus else onStartFocus,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    val startLabel = when {
                        sessionRunning -> "Return to active session"
                        uiState.selectedMode == FocusMode.POMODORO ->
                            "Start Pomodoro (${uiState.pomodoroConfig.focusMinutes}m)"
                        uiState.selectedMode == FocusMode.STOPWATCH -> "Start stopwatch"
                        else -> "Start ${uiState.selectedDurationMinutes}m focus"
                    }
                    Text(text = startLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // F11: Calm study companion nudge (opt-in, mutable)
        if (uiState.nudgesEnabled && !sessionRunning) {
            val remainingGoalMin = (uiState.dailyGoalMinutes - focusedMinutesToday).coerceAtLeast(0)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Anchor,
                        contentDescription = "DayAnchor companion",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (remainingGoalMin > 0) {
                                "$remainingGoalMin min left for today's goal"
                            } else {
                                "Daily goal reached — nice steady focus"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = "Tap Start whenever you're ready for a calm study block.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                    TextButton(onClick = onMuteNudges) {
                        Text("Mute")
                    }
                }
            }
        }

        // Protection health summary card
        ProtectionStatusCard(
            status = uiState.protectionHealth.status,
            enabledRuleCount = uiState.ruleSnapshot.rules.count { it.enabled },
            isSynced = uiState.protectionHealth.isRuleRevisionSynced,
            onReviewProtection = onOpenProtection,
        )

        // Daily study goal & today's progress card (F05)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Today's study goal",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "$focusedMinutesToday / ${uiState.dailyGoalMinutes} min",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                LinearProgressIndicator(
                    progress = { goalProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                )
                val summaryText = when (uiState.session.state) {
                    FocusSessionState.COMPLETED ->
                        "Last session completed (${uiState.session.elapsedSec / 60}m · ${uiState.session.subjectTag ?: "Study"})."
                    FocusSessionState.INTERRUPTED ->
                        "Last session ended early (${uiState.session.elapsedSec / 60}m elapsed)."
                    FocusSessionState.RUNNING, FocusSessionState.PAUSED ->
                        "Active timer: ${uiState.session.elapsedSec / 60}m elapsed."
                    FocusSessionState.IDLE ->
                        if (focusedMinutesToday == 0) {
                            "No completed sessions yet today. Start a focus block above."
                        } else {
                            "Completed ${focusedMinutesToday}m of focused study today."
                        }
                }
                Text(
                    text = summaryText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (showAddSubjectDialog) {
        var subjectInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddSubjectDialog = false },
            title = { Text("New subject") },
            text = {
                OutlinedTextField(
                    value = subjectInput,
                    onValueChange = { subjectInput = it },
                    singleLine = true,
                    placeholder = { Text("e.g. Physics, DSA, Essay") },
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddCustomSubject(subjectInput)
                        showAddSubjectDialog = false
                    },
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddSubjectDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showPomodoroDialog) {
        var focusMin by remember { mutableStateOf(uiState.pomodoroConfig.focusMinutes) }
        var shortBreak by remember { mutableStateOf(uiState.pomodoroConfig.shortBreakMinutes) }
        var longBreak by remember { mutableStateOf(uiState.pomodoroConfig.longBreakMinutes) }
        var rounds by remember { mutableStateOf(uiState.pomodoroConfig.roundsBeforeLongBreak) }

        AlertDialog(
            onDismissRequest = { showPomodoroDialog = false },
            title = { Text("Pomodoro settings") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Focus duration", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(15, 25, 45, 50).forEach { m ->
                            FilterChip(
                                selected = focusMin == m,
                                onClick = { focusMin = m },
                                label = { Text("${m}m") },
                            )
                        }
                    }
                    Text("Short / Long break", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(5 to 15, 10 to 20).forEach { (sb, lb) ->
                            FilterChip(
                                selected = shortBreak == sb,
                                onClick = {
                                    shortBreak = sb
                                    longBreak = lb
                                },
                                label = { Text("${sb}m / ${lb}m") },
                            )
                        }
                    }
                    Text("Rounds before long break", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(2, 3, 4).forEach { r ->
                            FilterChip(
                                selected = rounds == r,
                                onClick = { rounds = r },
                                label = { Text("$r rounds") },
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdatePomodoroConfig(
                            PomodoroConfig(
                                focusMinutes = focusMin,
                                shortBreakMinutes = shortBreak,
                                longBreakMinutes = longBreak,
                                roundsBeforeLongBreak = rounds,
                            ),
                        )
                        showPomodoroDialog = false
                    },
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPomodoroDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun ProtectionStatusCard(
    status: ProtectionStatus,
    enabledRuleCount: Int,
    isSynced: Boolean,
    onReviewProtection: () -> Unit,
) {
    val (label, detail, isWarning) = when (status) {
        ProtectionStatus.ACTIVE -> Triple(
            "Protection active",
            "$enabledRuleCount rule(s) enforced and synced.",
            false,
        )
        ProtectionStatus.SCHEDULED -> Triple(
            "Protection scheduled",
            "Rules will activate during your focus or scheduled window.",
            false,
        )
        ProtectionStatus.NEEDS_PERMISSION -> Triple(
            "Permission required",
            "Accessibility permission is off. Rules are saved, not enforced.",
            true,
        )
        ProtectionStatus.UNSUPPORTED -> Triple(
            "Service not bound",
            "Rules saved ($enabledRuleCount), waiting for enforcement service.",
            true,
        )
        ProtectionStatus.INACTIVE -> Triple(
            "Protection inactive",
            "No blocking rules are currently enabled.",
            false,
        )
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = if (isWarning) Icons.Outlined.WarningAmber else Icons.Outlined.Shield,
                    contentDescription = label,
                    tint = if (isWarning) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = label, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (!isSynced || status != ProtectionStatus.ACTIVE) {
                OutlinedButton(
                    onClick = onReviewProtection,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text("Inspect protection")
                }
            }
        }
    }
}
