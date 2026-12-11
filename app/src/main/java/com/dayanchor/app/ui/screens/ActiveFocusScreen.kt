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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.dayanchor.app.domain.policy.FocusMode
import com.dayanchor.app.domain.policy.FocusSessionState
import com.dayanchor.app.domain.policy.PomodoroPhase
import com.dayanchor.app.ui.DayAnchorUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ActiveFocusScreen(
    uiState: DayAnchorUiState,
    onPauseOrResume: () -> Unit,
    onFinish: () -> Unit,
    onCancel: () -> Unit,
    onEmergencyExit: () -> Unit,
    onOpenThemeAndSound: () -> Unit,
    onAddStudyStamp: (String, String) -> Unit,
    onDoneBackToToday: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val session = uiState.session
    val isStopwatch = session.mode == FocusMode.STOPWATCH
    val displaySeconds = if (isStopwatch) {
        session.elapsedSec
    } else {
        (session.plannedDurationSec - session.elapsedSec).coerceAtLeast(0)
    }
    val progress = if (!isStopwatch && session.plannedDurationSec > 0) {
        (session.elapsedSec.toFloat() / session.plannedDurationSec.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    var showEmergencyDialog by remember { mutableStateOf(false) }
    var stampSaved by remember(session.id) { mutableStateOf(false) }
    var selectedStamp by remember { mutableStateOf("Anchor") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val phaseHeader = when {
                session.state == FocusSessionState.COMPLETED -> "COMPLETED"
                session.state == FocusSessionState.INTERRUPTED -> "ENDED EARLY"
                session.state == FocusSessionState.PAUSED -> "PAUSED"
                session.mode == FocusMode.POMODORO -> {
                    val phaseLabel = when (session.pomodoroPhase) {
                        PomodoroPhase.FOCUS -> "FOCUS"
                        PomodoroPhase.SHORT_BREAK -> "SHORT BREAK"
                        PomodoroPhase.LONG_BREAK -> "LONG BREAK"
                    }
                    "ROUND ${session.currentRound}/${session.pomodoroConfig.roundsBeforeLongBreak} · $phaseLabel"
                }
                session.mode == FocusMode.STOPWATCH -> "STOPWATCH"
                else -> "FOCUS"
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Text(
                    text = phaseHeader,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
            Text(
                text = session.subjectTag ?: "General Study",
                style = MaterialTheme.typography.titleLarge,
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        text = formatMmSs(displaySeconds),
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (!isStopwatch) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            strokeCap = StrokeCap.Round,
                        )
                    }
                }
            }
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Protection status: ${uiState.protectionHealth.status.name.replace('_', ' ')}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (session.isStrictLockedNow) {
                        val endText = session.strictEndEpochMs?.let {
                            " · Ends at ${formatClockTime(it)}"
                        }.orEmpty()
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Strict Mode active$endText",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenThemeAndSound,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MusicNote,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        val soundText = if (uiState.appearancePrefs.soundMuted) {
                            "${uiState.appearancePrefs.soundId.displayName} (Muted)"
                        } else {
                            uiState.appearancePrefs.soundId.displayName
                        }
                        Text("Theme & Sound · $soundText")
                    }
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when (session.state) {
                FocusSessionState.RUNNING, FocusSessionState.PAUSED -> {
                    Button(
                        onClick = onPauseOrResume,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text(if (session.state == FocusSessionState.RUNNING) "Pause" else "Resume")
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedButton(
                            onClick = onFinish,
                            enabled = !session.isStrictLockedNow || isStopwatch,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Text("Finish")
                        }
                        if (session.isStrictLockedNow) {
                            TextButton(
                                onClick = { showEmergencyDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                            ) {
                                Text("Emergency exit")
                            }
                        } else {
                            TextButton(
                                onClick = onCancel,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                            ) {
                                Text("End early")
                            }
                        }
                    }
                }
                FocusSessionState.COMPLETED, FocusSessionState.INTERRUPTED, FocusSessionState.IDLE -> {
                    if (session.state == FocusSessionState.COMPLETED && !stampSaved) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text("Save a Study Stamp (optional)", style = MaterialTheme.typography.titleMedium)
                                @OptIn(ExperimentalLayoutApi::class)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("Anchor", "Deep Work", "Solved", "Notes").forEach { code ->
                                        FilterChip(
                                            selected = selectedStamp == code,
                                            onClick = { selectedStamp = code },
                                            label = { Text(code) },
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            onAddStudyStamp(selectedStamp, session.subjectTag ?: "Study")
                                            stampSaved = true
                                        },
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text("Save stamp")
                                    }
                                    TextButton(
                                        onClick = { stampSaved = true },
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text("Skip")
                                    }
                                }
                            }
                        }
                    }
                    Button(
                        onClick = onDoneBackToToday,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text("Back to Today")
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        }
    }

    if (showEmergencyDialog) {
        AlertDialog(
            onDismissRequest = { showEmergencyDialog = false },
            title = { Text("Emergency exit") },
            text = {
                Text(
                    "Strict Mode is active. Exiting now ends this focus session early and unlocks protection rule edits.",
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showEmergencyDialog = false
                        onEmergencyExit()
                    },
                ) {
                    Text("Exit session")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEmergencyDialog = false }) {
                    Text("Keep focusing")
                }
            },
        )
    }
}

private fun formatMmSs(totalSeconds: Int): String {
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.US, "%02d:%02d", minutes, seconds)
}

private fun formatClockTime(epochMs: Long): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(epochMs))
