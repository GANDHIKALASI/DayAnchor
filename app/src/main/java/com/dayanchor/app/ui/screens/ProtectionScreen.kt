package com.dayanchor.app.ui.screens

import android.content.Intent
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.dayanchor.app.data.local.InstalledAppInfo
import com.dayanchor.app.domain.policy.Rule
import com.dayanchor.app.domain.policy.RuleKind
import com.dayanchor.app.domain.policy.RuleScope
import com.dayanchor.app.ui.DayAnchorUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProtectionScreen(
    uiState: DayAnchorUiState,
    onToggleRule: (String) -> Unit,
    onCycleScope: (String) -> Unit,
    onAddWholeAppRule: (InstalledAppInfo, RuleScope) -> Unit,
    onRemoveRule: (String) -> Unit,
    onClearBlockHistory: () -> Unit,
    onAddDailyLimitRule: (InstalledAppInfo, Int) -> Unit,
    onToggleYouTubeStudyMode: (Boolean) -> Unit,
    onAddYouTubeChannel: (String) -> Unit,
    onRemoveYouTubeChannel: (String) -> Unit,
    onToggleAdultSiteBlocking: (Boolean) -> Unit,
    onToggleBrowserStudyMode: (Boolean) -> Unit,
    onAddBlockedDomain: (String) -> Unit,
    onRemoveBlockedDomain: (String) -> Unit,
    onAddStudyDomain: (String) -> Unit,
    onRemoveStudyDomain: (String) -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenUsageAccessSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectiveRules = uiState.ruleSnapshot.rules.filter { it.kind == RuleKind.SELECTIVE_VIEWER }
    val wholeAppRules = uiState.ruleSnapshot.rules.filter { it.kind == RuleKind.WHOLE_APP }
    val dailyLimitRules = uiState.ruleSnapshot.rules.filter { it.kind == RuleKind.DAILY_LIMIT }
    val strictLocked = uiState.session.isStrictLockedNow

    var showAppPicker by remember { mutableStateOf(false) }
    var showLimitPicker by remember { mutableStateOf(false) }
    var showAddChannelDialog by remember { mutableStateOf(false) }
    var showAddBlockedDomainDialog by remember { mutableStateOf(false) }
    var showAddStudyDomainDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val powerManager = remember(context) {
        context.getSystemService(PowerManager::class.java)
    }
    val ignoringBatteryOptimizations = remember(uiState.protectionHealth, powerManager) {
        powerManager?.isIgnoringBatteryOptimizations(context.packageName) ?: true
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column {
            Text(
                text = "Protection",
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(
                text = "Selective feed blocking & focus shields",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (strictLocked) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            ) {
                Text(
                    text = "Strict Mode active — rule changes are locked until your current focus round finishes.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(14.dp),
                )
            }
        }

        // Live OS health & permission recovery card (B12, S04)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(
                1.dp,
                if (uiState.protectionHealth.accessibilityEnabled && uiState.protectionHealth.serviceConnected) {
                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.outline
                },
            ),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Enforcement health",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    val healthy = uiState.protectionHealth.accessibilityEnabled &&
                        uiState.protectionHealth.serviceConnected
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (healthy) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
                        },
                    ) {
                        Text(
                            text = if (healthy) "READY" else "ACTION NEEDED",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (healthy) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.error
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
                Text(
                    text = "Accessibility permission: " +
                        if (uiState.protectionHealth.accessibilityEnabled) "Granted" else "Missing",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = "Usage access permission: " +
                        if (uiState.protectionHealth.usageAccessEnabled) "Granted" else "Not granted (optional for B01)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Service binding: " +
                        if (uiState.protectionHealth.serviceConnected) {
                            "Connected · rule rev ${uiState.protectionHealth.appliedRevision}/${uiState.protectionHealth.desiredRevision}"
                        } else {
                            "Not connected"
                        },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Recorded shield events: ${uiState.recentBlockCount}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Background battery: " +
                        if (ignoringBatteryOptimizations) "Unrestricted" else "Optimized (may pause service)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (ignoringBatteryOptimizations) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.error
                    },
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (!uiState.protectionHealth.usageAccessEnabled) {
                        OutlinedButton(
                            onClick = onOpenUsageAccessSettings,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text("Usage access")
                        }
                    }
                    if (!ignoringBatteryOptimizations) {
                        OutlinedButton(
                            onClick = {
                                context.startActivity(
                                    Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
                                )
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text("Battery settings")
                        }
                    }
                    if (uiState.recentBlockCount > 0) {
                        TextButton(
                            onClick = onClearBlockHistory,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Clear local history")
                        }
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
            text = "Closes recognized Reels & Shorts viewers while keeping DMs, search, and normal videos usable.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        selectiveRules.forEach { rule ->
            RuleCard(
                rule = rule,
                usableHint = when (rule.packageName) {
                    "com.instagram.android" -> "DMs, conversation composer, feed & search stay usable."
                    "com.google.android.youtube" -> "Search, playlists & normal lectures stay usable."
                    "com.facebook.katana" -> "Experimental: full-screen Reels only; feed & search stay usable. Pending device verification."
                    "com.snapchat.android" -> "Experimental: full-screen Spotlight only; chat & camera stay usable. Pending device verification."
                    else -> "Ordinary navigation stays usable."
                },
                serviceConnected = uiState.protectionHealth.serviceConnected,
                removable = false,
                enabledControls = !strictLocked,
                onToggle = { onToggleRule(rule.id) },
                onCycleScope = { onCycleScope(rule.id) },
                onRemove = {},
            )
        }

        // Whole-app blocking section (B01, B05)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Block entire apps",
                style = MaterialTheme.typography.titleLarge,
            )
            OutlinedButton(
                onClick = { showAppPicker = true },
                enabled = !strictLocked,
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add app")
            }
        }
        if (wholeAppRules.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Text(
                    text = "No whole-app blocks configured. Tap Add app to choose an installed app.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
        } else {
            wholeAppRules.forEach { rule ->
                RuleCard(
                    rule = rule,
                    usableHint = "Shows DayAnchor shield when ${scopeLabel(rule.scope).lowercase()}.",
                    serviceConnected = uiState.protectionHealth.serviceConnected,
                    removable = true,
                    enabledControls = !strictLocked,
                    onToggle = { onToggleRule(rule.id) },
                    onCycleScope = { onCycleScope(rule.id) },
                    onRemove = { onRemoveRule(rule.id) },
                )
            }
        }

        // B06: Daily app limits section
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Daily app limits",
                style = MaterialTheme.typography.titleLarge,
            )
            OutlinedButton(
                onClick = { showLimitPicker = true },
                enabled = !strictLocked,
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add limit")
            }
        }
        if (dailyLimitRules.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Text(
                    text = if (uiState.protectionHealth.usageAccessEnabled) {
                        "No daily app limits set. Tap Add limit to set a daily minute quota."
                    } else {
                        "Grant Usage access above to track and enforce daily app limits."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
        } else {
            dailyLimitRules.forEach { rule ->
                val usedMin = uiState.ruleSnapshot.dailyUsageMinutesByPackage[rule.packageName] ?: 0
                val limitMin = rule.dailyLimitMinutes ?: 30
                val remainingMin = (limitMin - usedMin).coerceAtLeast(0)
                RuleCard(
                    rule = rule,
                    usableHint = "Used ${usedMin}m / ${limitMin}m today · ${remainingMin}m remaining.",
                    serviceConnected = uiState.protectionHealth.serviceConnected,
                    removable = true,
                    enabledControls = !strictLocked,
                    onToggle = { onToggleRule(rule.id) },
                    onCycleScope = { onCycleScope(rule.id) },
                    onRemove = { onRemoveRule(rule.id) },
                )
            }
        }

        // B09: YouTube Study Mode section
        Text(
            text = "YouTube Study Mode",
            style = MaterialTheme.typography.titleLarge,
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "Study channels allowlist", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Keeps Shorts closed and blocks videos from channels outside your study list.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = uiState.youtubeStudyConfig.enabled,
                        enabled = !strictLocked,
                        onCheckedChange = onToggleYouTubeStudyMode,
                        modifier = Modifier.semantics {
                            contentDescription = "Toggle YouTube Study Mode"
                        },
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    uiState.youtubeStudyConfig.allowedChannels.forEach { channel ->
                        AssistChip(
                            onClick = { if (!strictLocked) onRemoveYouTubeChannel(channel) },
                            label = { Text(channel) },
                            trailingIcon = {
                                Icon(
                                    Icons.Outlined.Close,
                                    contentDescription = "Remove $channel",
                                )
                            },
                        )
                    }
                    AssistChip(
                        onClick = { showAddChannelDialog = true },
                        leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                        label = { Text("Add channel") },
                    )
                }
            }
        }

        // B10 & B11: Website Blocking & Browser Study Mode section
        Text(
            text = "Study sites & Websites",
            style = MaterialTheme.typography.titleLarge,
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Supports Chrome, Brave, Firefox, Samsung Internet, Edge, and Opera via on-device URL bar checks (no traffic interception).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "Adult-site filtering", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Blocks known adult domains in supported browsers.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = uiState.websitePolicyConfig.blockAdultSites,
                        enabled = !strictLocked,
                        onCheckedChange = onToggleAdultSiteBlocking,
                        modifier = Modifier.semantics {
                            contentDescription = "Toggle adult site filtering"
                        },
                    )
                }

                HorizontalDivider()

                Text(text = "Blocked domains", style = MaterialTheme.typography.titleMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    uiState.websitePolicyConfig.blockedDomains.forEach { domain ->
                        AssistChip(
                            onClick = { if (!strictLocked) onRemoveBlockedDomain(domain) },
                            label = { Text(domain) },
                            trailingIcon = {
                                Icon(Icons.Outlined.Close, contentDescription = "Remove $domain")
                            },
                        )
                    }
                    AssistChip(
                        onClick = { showAddBlockedDomainDialog = true },
                        leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                        label = { Text("Block site") },
                    )
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "Browser Study Mode", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Allow only your study domains in supported browsers.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = uiState.websitePolicyConfig.browserStudyModeEnabled,
                        enabled = !strictLocked,
                        onCheckedChange = onToggleBrowserStudyMode,
                        modifier = Modifier.semantics {
                            contentDescription = "Toggle Browser Study Mode"
                        },
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    uiState.websitePolicyConfig.allowedStudyDomains.forEach { domain ->
                        AssistChip(
                            onClick = { if (!strictLocked) onRemoveStudyDomain(domain) },
                            label = { Text(domain) },
                            trailingIcon = {
                                Icon(Icons.Outlined.Close, contentDescription = "Remove $domain")
                            },
                        )
                    }
                    AssistChip(
                        onClick = { showAddStudyDomainDialog = true },
                        leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                        label = { Text("Allow site") },
                    )
                }
            }
        }
    }

    if (showAppPicker) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var query by remember { mutableStateOf("") }
        var selectedScope by remember { mutableStateOf(RuleScope.TIMED_FOCUS) }

        val filteredApps = remember(uiState.installedApps, query) {
            val q = query.trim().lowercase()
            if (q.isEmpty()) uiState.installedApps
            else uiState.installedApps.filter {
                it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
            }
        }

        ModalBottomSheet(
            onDismissRequest = { showAppPicker = false },
            sheetState = sheetState,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Choose an app to block",
                    style = MaterialTheme.typography.titleLarge,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RuleScope.entries.forEach { scope ->
                        FilterChip(
                            selected = selectedScope == scope,
                            onClick = { selectedScope = scope },
                            label = { Text(scopeLabel(scope)) },
                        )
                    }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    placeholder = { Text("Search installed apps") },
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp),
                ) {
                    items(filteredApps, key = { it.packageName }) { appInfo ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onAddWholeAppRule(appInfo, selectedScope)
                                    showAppPicker = false
                                }
                                .padding(vertical = 12.dp),
                        ) {
                            Text(text = appInfo.label, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = appInfo.packageName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        HorizontalDivider()
                    }
                }
            }
        }
    }

    if (showLimitPicker) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var query by remember { mutableStateOf("") }
        var limitMin by remember { mutableStateOf(30) }

        val filteredApps = remember(uiState.installedApps, query) {
            val q = query.trim().lowercase()
            if (q.isEmpty()) uiState.installedApps
            else uiState.installedApps.filter {
                it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
            }
        }

        ModalBottomSheet(
            onDismissRequest = { showLimitPicker = false },
            sheetState = sheetState,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Set daily app limit",
                    style = MaterialTheme.typography.titleLarge,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(15, 30, 60, 90).forEach { mins ->
                        FilterChip(
                            selected = limitMin == mins,
                            onClick = { limitMin = mins },
                            label = { Text("${mins}m / day") },
                        )
                    }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    placeholder = { Text("Search installed apps") },
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                ) {
                    items(filteredApps, key = { it.packageName }) { appInfo ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onAddDailyLimitRule(appInfo, limitMin)
                                    showLimitPicker = false
                                }
                                .padding(vertical = 12.dp),
                        ) {
                            Text(text = appInfo.label, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = appInfo.packageName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        HorizontalDivider()
                    }
                }
            }
        }
    }

    if (showAddChannelDialog) {
        TextInputDialog(
            title = "Add study channel",
            placeholder = "e.g. MIT OpenCourseWare",
            onConfirm = {
                onAddYouTubeChannel(it)
                showAddChannelDialog = false
            },
            onDismiss = { showAddChannelDialog = false },
        )
    }
    if (showAddBlockedDomainDialog) {
        TextInputDialog(
            title = "Block website domain",
            placeholder = "e.g. reddit.com",
            onConfirm = {
                onAddBlockedDomain(it)
                showAddBlockedDomainDialog = false
            },
            onDismiss = { showAddBlockedDomainDialog = false },
        )
    }
    if (showAddStudyDomainDialog) {
        TextInputDialog(
            title = "Allow study domain",
            placeholder = "e.g. wikipedia.org",
            onConfirm = {
                onAddStudyDomain(it)
                showAddStudyDomainDialog = false
            },
            onDismiss = { showAddStudyDomainDialog = false },
        )
    }
}

@Composable
private fun TextInputDialog(
    title: String,
    placeholder: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var input by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                singleLine = true,
                placeholder = { Text(placeholder) },
            )
        },
        confirmButton = {
            Button(onClick = { onConfirm(input) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
private fun RuleCard(
    rule: Rule,
    usableHint: String,
    serviceConnected: Boolean,
    removable: Boolean,
    enabledControls: Boolean,
    onToggle: () -> Unit,
    onCycleScope: () -> Unit,
    onRemove: () -> Unit,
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
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(text = rule.appLabel, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = usableHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AssistChip(
                        onClick = onCycleScope,
                        enabled = enabledControls,
                        label = { Text(scopeLabel(rule.scope)) },
                    )
                    val stateNote = when {
                        !rule.enabled -> "Off"
                        serviceConnected -> "Synced"
                        else -> "Saved · service off"
                    }
                    Text(
                        text = stateNote,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            if (removable) {
                IconButton(onClick = onRemove, enabled = enabledControls) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Remove ${rule.appLabel} rule",
                    )
                }
            }
            Switch(
                checked = rule.enabled,
                enabled = enabledControls,
                onCheckedChange = { onToggle() },
                modifier = Modifier.semantics {
                    contentDescription = "Toggle ${rule.appLabel} protection rule"
                },
            )
        }
    }
}

private fun scopeLabel(scope: RuleScope): String = when (scope) {
    RuleScope.ALWAYS_ON -> "Always on"
    RuleScope.TIMED_FOCUS -> "Focus only"
    RuleScope.SCHEDULED -> "Scheduled"
}
