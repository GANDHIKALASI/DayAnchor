package com.dayanchor.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.dayanchor.app.domain.policy.FocusSchedule
import com.dayanchor.app.domain.policy.ScheduleEvaluator
import com.dayanchor.app.ui.DayAnchorUiState
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlanScreen(
    uiState: DayAnchorUiState,
    onAddSchedule: (FocusSchedule) -> Unit,
    onToggleSchedule: (String) -> Unit,
    onSnoozeSchedule: (String) -> Unit,
    onClearSnooze: (String) -> Unit,
    onRemoveSchedule: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showAddDialog by remember { mutableStateOf(false) }
    val nowMs = System.currentTimeMillis()
    val snoozedSchedule = uiState.schedules.firstOrNull {
        it.enabled && it.snoozedUntilEpochMs != null && it.snoozedUntilEpochMs > nowMs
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
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = "Plan",
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    text = "Recurring focus windows",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            OutlinedButton(
                onClick = { showAddDialog = true },
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add schedule")
            }
        }

        if (uiState.activeSchedule != null) {
            val active = uiState.activeSchedule
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Active schedule: ${active.label}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        text = "${ScheduleEvaluator.formatMinutesOfDay(active.startMinutesOfDay)} – " +
                            ScheduleEvaluator.formatMinutesOfDay(active.endMinutesOfDay),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    OutlinedButton(onClick = { onSnoozeSchedule(active.id) }) {
                        Text("Snooze 15m")
                    }
                }
            }
        } else if (snoozedSchedule != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Paused: ${snoozedSchedule.label}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        Text(
                            text = "Snoozed for 15m",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                    TextButton(onClick = { onClearSnooze(snoozedSchedule.id) }) {
                        Text("Resume")
                    }
                }
            }
        }

        if (uiState.schedules.isEmpty()) {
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
                    Text(
                        text = "No scheduled focus blocks yet",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "Tap Add schedule to set recurring study windows that automatically activate Scheduled protection rules.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            uiState.schedules.forEach { schedule ->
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
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(text = schedule.label, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${ScheduleEvaluator.formatMinutesOfDay(schedule.startMinutesOfDay)} – " +
                                    ScheduleEvaluator.formatMinutesOfDay(schedule.endMinutesOfDay),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = formatWeekdays(schedule.daysOfWeek),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        IconButton(onClick = { onRemoveSchedule(schedule.id) }) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Remove ${schedule.label}",
                            )
                        }
                        Switch(
                            checked = schedule.enabled,
                            onCheckedChange = { onToggleSchedule(schedule.id) },
                            modifier = Modifier.semantics {
                                contentDescription = "Toggle ${schedule.label} schedule"
                            },
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var label by remember { mutableStateOf("Morning Study") }
        var selectedDays by remember { mutableStateOf(setOf(1, 2, 3, 4, 5)) }
        var windowPair by remember { mutableStateOf((9 * 60) to (11 * 60)) }

        val candidate = FocusSchedule(
            id = UUID.randomUUID().toString(),
            label = label.trim().ifEmpty { "Study Block" },
            daysOfWeek = selectedDays,
            startMinutesOfDay = windowPair.first,
            endMinutesOfDay = windowPair.second,
            enabled = true,
        )
        val hasOverlap = ScheduleEvaluator.hasOverlap(candidate, uiState.schedules)

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("New focus schedule") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        singleLine = true,
                        label = { Text("Label") },
                    )
                    Text("Days", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            1 to "Mon",
                            2 to "Tue",
                            3 to "Wed",
                            4 to "Thu",
                            5 to "Fri",
                            6 to "Sat",
                            7 to "Sun",
                        ).forEach { (iso, name) ->
                            FilterChip(
                                selected = iso in selectedDays,
                                onClick = {
                                    selectedDays = if (iso in selectedDays) {
                                        selectedDays - iso
                                    } else {
                                        selectedDays + iso
                                    }
                                },
                                label = { Text(name) },
                            )
                        }
                    }
                    Text("Time window", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            (6 * 60) to (8 * 60),
                            (9 * 60) to (11 * 60),
                            (14 * 60) to (17 * 60),
                            (20 * 60) to (22 * 60),
                            (22 * 60) to (6 * 60),
                        ).forEach { pair ->
                            val text = "${ScheduleEvaluator.formatMinutesOfDay(pair.first)}–" +
                                ScheduleEvaluator.formatMinutesOfDay(pair.second)
                            FilterChip(
                                selected = windowPair == pair,
                                onClick = { windowPair = pair },
                                label = { Text(text) },
                            )
                        }
                    }
                    if (hasOverlap) {
                        Text(
                            text = "Note: overlaps with an existing schedule on at least one day.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = selectedDays.isNotEmpty(),
                    onClick = {
                        onAddSchedule(candidate)
                        showAddDialog = false
                    },
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

private fun formatWeekdays(days: Set<Int>): String {
    val names = mapOf(1 to "Mon", 2 to "Tue", 3 to "Wed", 4 to "Thu", 5 to "Fri", 6 to "Sat", 7 to "Sun")
    return days.sorted().mapNotNull { names[it] }.joinToString(" · ")
}

@Composable
fun ProgressScreen(
    uiState: DayAnchorUiState,
    onCycleAppCategory: (String) -> Unit,
    onDeleteStudyStamp: (String) -> Unit,
    onOpenUsageAccessSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusedMin = uiState.todayFocusedSeconds / 60
    val goalProgress = if (uiState.dailyGoalMinutes > 0) {
        (focusedMin.toFloat() / uiState.dailyGoalMinutes.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val maxDayMin = (uiState.last7DaysFocus.maxOfOrNull { it.minutes } ?: 0).coerceAtLeast(30)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column {
            Text(
                text = "Progress",
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(
                text = "Streaks, focus trend & app usage",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Goal & Streak card (I03)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(text = "Today's focus", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "$focusedMin / ${uiState.dailyGoalMinutes} min",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                LinearProgressIndicator(
                    progress = { goalProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = StrokeCap.Round,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Study streak: ${uiState.streakDays} day(s)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Shield events: ${uiState.recentBlockCount}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // 7-day focus trend bar chart (I03)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(text = "Last 7 days", style = MaterialTheme.typography.titleMedium)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    uiState.last7DaysFocus.forEach { day ->
                        val ratio = (day.minutes.toFloat() / maxDayMin.toFloat()).coerceIn(0.06f, 1f)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = "${day.minutes}m",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .width(18.dp)
                                    .height((60 * ratio).dp)
                                    .background(
                                        color = if (day.minutes > 0) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        },
                                        shape = RoundedCornerShape(6.dp),
                                    ),
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = day.shortLabel,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }
        }

        // Subject breakdown (I03)
        if (uiState.subjectTotals.isNotEmpty()) {
            Text(text = "By subject", style = MaterialTheme.typography.titleLarge)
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
                    uiState.subjectTotals.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(text = item.subject, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = "${item.minutes} min",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }

        // App Screen Time & Categories (I01, I02)
        Text(text = "Screen time & categories", style = MaterialTheme.typography.titleLarge)
        if (!uiState.protectionHealth.usageAccessEnabled) {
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
                    Text(
                        text = "Usage access unavailable",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "Grant Android Usage access to view real daily screen time and Productive / Distracting / Other app breakdowns.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(
                        onClick = onOpenUsageAccessSettings,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Open Usage access settings")
                    }
                }
            }
        } else {
            val breakdown = uiState.categoryBreakdown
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
                    Text(
                        text = "Productive ${breakdown.productiveMinutes}m · Distracting ${breakdown.distractingMinutes}m · Other ${breakdown.otherMinutes}m",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    if (uiState.appUsageList.isEmpty()) {
                        Text(
                            text = "No foreground app usage recorded yet today.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        uiState.appUsageList.forEach { app ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = app.appLabel, style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        text = "${app.minutesToday}m today",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                AssistChip(
                                    onClick = { onCycleAppCategory(app.packageName) },
                                    label = { Text(app.category.label) },
                                )
                            }
                        }
                    }
                }
            }
        }

        if (uiState.studyStamps.isNotEmpty()) {
            Text(text = "Stamp Book", style = MaterialTheme.typography.titleLarge)
            uiState.studyStamps.forEach { stamp ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "${stamp.stampCode} · ${stamp.subjectTag}", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = stamp.localDateKey,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { onDeleteStudyStamp(stamp.id) }) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Delete stamp",
                            )
                        }
                    }
                }
            }
        }

        Text(
            text = "Recent sessions",
            style = MaterialTheme.typography.titleLarge,
        )
        if (uiState.focusHistory.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Text(
                    text = "No saved focus sessions yet. Complete a Countdown, Pomodoro, or Stopwatch session to see it here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
        } else {
            uiState.focusHistory.forEach { entry ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(text = entry.subjectTag, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${entry.mode.lowercase().replaceFirstChar { it.uppercase() }} · " +
                                    if (entry.completedNormally) "Completed" else "Ended early",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = "${(entry.durationSec / 60).coerceAtLeast(1)}m",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}
