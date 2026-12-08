package com.dayanchor.app.domain.backup

import com.dayanchor.app.domain.insights.AppCategory
import com.dayanchor.app.domain.policy.FocusSchedule
import com.dayanchor.app.domain.policy.Rule
import com.dayanchor.app.domain.policy.RuleKind
import com.dayanchor.app.domain.policy.RuleScope
import com.dayanchor.app.domain.policy.RuleSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupSerializerTest {

    @Test
    fun roundTripPreservesRulesSchedulesHistoryAndOverrides() {
        val original = DayAnchorBackup(
            schemaVersion = 1,
            exportedAtEpochMs = 1_700_000_000_000L,
            ruleSnapshot = RuleSnapshot(
                revision = 5L,
                updatedAtEpochMs = 1_700_000_000_000L,
                rules = listOf(
                    Rule(
                        id = "r1",
                        packageName = "com.instagram.android",
                        appLabel = "Instagram",
                        kind = RuleKind.SELECTIVE_VIEWER,
                        scope = RuleScope.ALWAYS_ON,
                        enabled = true,
                    ),
                ),
            ),
            schedules = listOf(FocusSchedule(id = "s1", label = "Morning")),
            subjects = listOf("Math", "Coding"),
            dailyGoalMinutes = 90,
            appCategoryOverrides = mapOf("com.example.app" to AppCategory.PRODUCTIVE),
            focusHistory = listOf(
                BackupHistoryItem("h1", 100L, "2026-12-08", "Math", "POMODORO", 1500, true),
            ),
        )

        val encoded = BackupSerializer.encode(original)
        val decoded = BackupSerializer.decode(encoded).getOrThrow()
        assertEquals(original, decoded)
    }

    @Test
    fun unsupportedFutureSchemaVersionFailsCleanly() {
        val badJson = """{"schemaVersion":99,"exportedAtEpochMs":0,"ruleSnapshot":{"revision":1,"updatedAtEpochMs":0,"rules":[]}}"""
        val result = BackupSerializer.decode(badJson)
        assertTrue(result.isFailure)
    }
}

