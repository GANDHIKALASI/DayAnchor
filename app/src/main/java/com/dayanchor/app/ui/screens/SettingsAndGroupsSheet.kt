package com.dayanchor.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.dayanchor.app.data.remote.FocusGroupConfig
import com.dayanchor.app.data.remote.RoomLeaderboardResponse
import com.dayanchor.app.ui.DayAnchorUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsAndGroupsSheet(
    uiState: DayAnchorUiState,
    backupStatusMessage: String?,
    groupRoom: RoomLeaderboardResponse?,
    groupStatusMessage: String?,
    onSetDailyGoal: (Int) -> Unit,
    onSetNudgesEnabled: (Boolean) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onJoinOrSyncGroup: (FocusGroupConfig) -> Unit,
    onLeaveGroup: () -> Unit,
    onClearFocusHistory: () -> Unit,
    onClearBlockHistory: () -> Unit,
    onReopenOnboarding: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var serverUrl by remember(uiState.focusGroupConfig) {
        mutableStateOf(uiState.focusGroupConfig.serverUrl)
    }
    var inviteCode by remember(uiState.focusGroupConfig) {
        mutableStateOf(uiState.focusGroupConfig.inviteCode)
    }
    var displayName by remember(uiState.focusGroupConfig) {
        mutableStateOf(uiState.focusGroupConfig.displayName)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "Settings & Focus Groups",
                style = MaterialTheme.typography.titleLarge,
            )

            // Daily Goal & Companion Nudges
            Text(text = "Daily study goal", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(60, 90, 120, 180, 240).forEach { mins ->
                    FilterChip(
                        selected = uiState.dailyGoalMinutes == mins,
                        onClick = { onSetDailyGoal(mins) },
                        label = { Text("${mins}m") },
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "Study companion nudges", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Shows a gentle daily-goal reminder on Today.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = uiState.nudgesEnabled,
                    onCheckedChange = onSetNudgesEnabled,
                )
            }

            HorizontalDivider()

            // I08: Backup & Restore
            Text(text = "Local backup & restore", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Export or import your rules, schedules, subjects, and study history as versioned JSON.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onExportBackup,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Export JSON")
                }
                OutlinedButton(
                    onClick = onImportBackup,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Import JSON")
                }
            }
            if (!backupStatusMessage.isNullOrBlank()) {
                Text(
                    text = backupStatusMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            HorizontalDivider()

            // S01-S03: Opt-in Self-Hosted Focus Groups
            Text(text = "Focus Groups (opt-in self-hosted)", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Solo local focus works without any server. Connect a self-hosted DayAnchor instance to share study streaks with friends.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = serverUrl,
                onValueChange = { serverUrl = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Server URL") },
                placeholder = { Text("https://focus.example.com") },
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = inviteCode,
                    onValueChange = { inviteCode = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    label = { Text("Invite code") },
                )
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    label = { Text("Display name") },
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = {
                        onJoinOrSyncGroup(
                            FocusGroupConfig(
                                serverUrl = serverUrl,
                                inviteCode = inviteCode,
                                displayName = displayName,
                                syncEnabled = true,
                            ),
                        )
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Sync room")
                }
                if (uiState.focusGroupConfig.syncEnabled) {
                    OutlinedButton(
                        onClick = onLeaveGroup,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Leave")
                    }
                }
            }
            if (!groupStatusMessage.isNullOrBlank()) {
                Text(
                    text = groupStatusMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (groupRoom != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(text = groupRoom.roomName, style = MaterialTheme.typography.titleMedium)
                        groupRoom.members.forEach { member ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = member.displayName + if (member.isFocusingNow) " (Focusing)" else "",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Text(
                                    text = "${member.focusedMinutesToday}m · ${member.streakDays}d",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider()

            // S04: Local data deletion
            Text(text = "Privacy & local data", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextButton(onClick = onClearFocusHistory, modifier = Modifier.weight(1f)) {
                    Text("Clear study history")
                }
                TextButton(onClick = onClearBlockHistory, modifier = Modifier.weight(1f)) {
                    Text("Clear shield events")
                }
            }
            OutlinedButton(
                onClick = {
                    onDismiss()
                    onReopenOnboarding()
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Update study track & onboarding")
            }
        }
    }
}

