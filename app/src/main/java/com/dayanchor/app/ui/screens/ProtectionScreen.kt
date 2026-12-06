package com.dayanchor.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.dayanchor.app.domain.policy.Rule
import com.dayanchor.app.domain.policy.RuleKind
import com.dayanchor.app.ui.DayAnchorUiState

@Composable
fun ProtectionScreen(
    uiState: DayAnchorUiState,
    onToggleRule: (String) -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectiveRules = uiState.ruleSnapshot.rules.filter { it.kind == RuleKind.SELECTIVE_VIEWER }
    val wholeAppRules = uiState.ruleSnapshot.rules.filter { it.kind == RuleKind.WHOLE_APP }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = "Protection",
            style = MaterialTheme.typography.headlineMedium,
        )

        // Live OS health & permission recovery card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Enforcement health",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "Accessibility permission: " +
                        if (uiState.protectionHealth.accessibilityEnabled) "Granted" else "Missing",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = "Service binding: " +
                        if (uiState.protectionHealth.serviceConnected) {
                            "Connected (rev ${uiState.protectionHealth.appliedRevision}/${uiState.protectionHealth.desiredRevision})"
                        } else {
                            "Not connected yet (pending DA-03 service)"
                        },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!uiState.protectionHealth.accessibilityEnabled) {
                    Button(
                        onClick = onOpenAccessibilitySettings,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text("Open Accessibility settings")
                    }
                }
            }
        }

        // Selective Reels & Shorts section
        Text(
            text = "Stop Reels & Shorts",
            style = MaterialTheme.typography.titleLarge,
        )
        Text(
            text = "Closes short-video viewers while keeping useful parts of the app available.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        selectiveRules.forEach { rule ->
            RuleCard(
                rule = rule,
                usableHint = when (rule.packageName) {
                    "com.instagram.android" -> "DMs, conversation composer, feed & search stay usable."
                    "com.google.android.youtube" -> "Search, playlists & normal lectures stay usable."
                    else -> "Ordinary navigation stays usable."
                },
                serviceConnected = uiState.protectionHealth.serviceConnected,
                onToggle = { onToggleRule(rule.id) },
            )
        }

        // Whole-app blocking section (kept visibly separate)
        Text(
            text = "Block entire apps",
            style = MaterialTheme.typography.titleLarge,
        )
        if (wholeAppRules.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Text(
                    text = "No whole-app blocks configured. Installed-app picker arrives in DA-03.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
        } else {
            wholeAppRules.forEach { rule ->
                RuleCard(
                    rule = rule,
                    usableHint = "Blocks the entire app when ${rule.scope.name.lowercase().replace('_', ' ')}.",
                    serviceConnected = uiState.protectionHealth.serviceConnected,
                    onToggle = { onToggleRule(rule.id) },
                )
            }
        }
    }
}

@Composable
private fun RuleCard(
    rule: Rule,
    usableHint: String,
    serviceConnected: Boolean,
    onToggle: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(text = rule.appLabel, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = usableHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val stateNote = when {
                    !rule.enabled -> "Preference: Off"
                    serviceConnected -> "Enforced (${rule.scope.name.lowercase().replace('_', ' ')})"
                    else -> "Saved preference · awaiting active service"
                }
                Text(
                    text = stateNote,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Switch(
                checked = rule.enabled,
                onCheckedChange = { onToggle() },
                modifier = Modifier.semantics {
                    contentDescription = "Toggle ${rule.appLabel} protection rule"
                },
            )
        }
    }
}

