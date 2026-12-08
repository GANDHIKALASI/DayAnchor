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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.unit.dp
import com.dayanchor.app.domain.policy.ExamCatalog
import com.dayanchor.app.domain.policy.OnboardingProfile

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    initialProfile: OnboardingProfile,
    onComplete: (OnboardingProfile) -> Unit,
    onSkipExamFree: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedExam by remember { mutableStateOf(initialProfile.examName) }
    var selectedYear by remember { mutableStateOf(initialProfile.examYear ?: 2027) }
    var selectedGoalMin by remember { mutableStateOf(initialProfile.dailyGoalMinutes) }
    var createStarterSchedule by remember { mutableStateOf(initialProfile.createStarterSchedule) }

    val matchingExams = remember(searchQuery) { ExamCatalog.search(searchQuery) }

    Scaffold(modifier = modifier) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Welcome to DayAnchor",
                style = MaterialTheme.typography.headlineMedium,
            )
            TextButton(onClick = onSkipExamFree) {
                Text("Skip")
            }
        }

        Text(
            text = "Protect your study time without losing messages or lectures. No extra permissions are needed to start your first focus session.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "What are you studying for? (optional)",
                    style = MaterialTheme.typography.titleMedium,
                )
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    placeholder = { Text("Search JEE, NEET, UPSC, SAT, Coding...") },
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    matchingExams.forEach { exam ->
                        FilterChip(
                            selected = selectedExam == exam.name,
                            onClick = {
                                selectedExam = if (selectedExam == exam.name) null else exam.name
                            },
                            label = { Text(exam.name) },
                        )
                    }
                }

                if (selectedExam != null) {
                    Text("Target year", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(2026, 2027, 2028).forEach { yr ->
                            FilterChip(
                                selected = selectedYear == yr,
                                onClick = { selectedYear = yr },
                                label = { Text("$yr") },
                            )
                        }
                    }
                }

                Text("Daily study goal", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(60, 90, 120, 180).forEach { mins ->
                        FilterChip(
                            selected = selectedGoalMin == mins,
                            onClick = { selectedGoalMin = mins },
                            label = { Text("${mins}m / day") },
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Add starter weekday schedule",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "Creates a 09:00–11:00 Mon–Fri study block in Plan.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = createStarterSchedule,
                        onCheckedChange = { createStarterSchedule = it },
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Button(
            onClick = {
                val region = ExamCatalog.ALL_EXAMS.firstOrNull { it.name == selectedExam }?.region ?: "India"
                onComplete(
                    OnboardingProfile(
                        completed = true,
                        examName = selectedExam,
                        examYear = if (selectedExam != null) selectedYear else null,
                        region = region,
                        dailyGoalMinutes = selectedGoalMin,
                        createStarterSchedule = createStarterSchedule,
                    ),
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(14.dp),
        ) {
            Text("Continue to Today")
        }

        OutlinedButton(
            onClick = onSkipExamFree,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(14.dp),
        ) {
            Text("Exam-free setup")
        }
        }
    }
}

