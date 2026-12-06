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
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.dayanchor.app.domain.policy.FocusSessionState
import com.dayanchor.app.domain.policy.ProtectionStatus
import com.dayanchor.app.ui.DayAnchorUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodayScreen(
    uiState: DayAnchorUiState,
    onSelectDuration: (Int) -> Unit,
    onSelectSubject: (String) -> Unit,
    onStartFocus: () -> Unit,
    onOpenActiveFocus: () -> Unit,
    onOpenProtection: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val durations = listOf(15, 25, 45, 60)
    val subjects = listOf("General Study", "Math", "Reading", "Coding")
    val sessionRunning = uiState.session.state == FocusSessionState.RUNNING ||
        uiState.session.state == FocusSessionState.PAUSED

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = "Today",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )

        // Primary focus launch card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = if (sessionRunning) "Session in progress" else "Ready to focus",
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = if (sessionRunning) {
                        "Subject: ${uiState.session.subjectTag ?: "General Study"}"
                    } else {
                        "Pick a duration and subject. Short-video protection stays separate from whole-app blocking."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (!sessionRunning) {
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

                    Text(
                        text = "Subject",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        subjects.forEach { subject ->
                            FilterChip(
                                selected = uiState.selectedSubject == subject,
                                onClick = { onSelectSubject(subject) },
                                label = { Text(subject) },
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
                    Text(
                        text = if (sessionRunning) {
                            "Return to active session"
                        } else {
                            "Start ${uiState.selectedDurationMinutes}m focus"
                        },
                        style = MaterialTheme.typography.labelLarge,
                    )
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

        // Honest summary of today's activity
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "Session summary",
                    style = MaterialTheme.typography.titleMedium,
                )
                val summaryText = when (uiState.session.state) {
                    FocusSessionState.COMPLETED ->
                        "Last session completed (${uiState.session.elapsedSec / 60}m · ${uiState.session.subjectTag ?: "Study"})."
                    FocusSessionState.INTERRUPTED ->
                        "Last session ended early (${uiState.session.elapsedSec / 60}m elapsed)."
                    FocusSessionState.RUNNING, FocusSessionState.PAUSED ->
                        "Active timer: ${uiState.session.elapsedSec / 60}m elapsed of ${uiState.session.plannedDurationSec / 60}m."
                    FocusSessionState.IDLE ->
                        "No completed sessions yet today. Start a focus block above."
                }
                Text(
                    text = summaryText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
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
            "Rules will activate during your scheduled window.",
            false,
        )
        ProtectionStatus.NEEDS_PERMISSION -> Triple(
            "Permission required",
            "Accessibility permission is off. Rules are saved, not enforced.",
            true,
        )
        ProtectionStatus.UNSUPPORTED -> Triple(
            "Service not bound",
            "Rules saved ($enabledRuleCount), waiting for enforcement service (DA-03).",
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

