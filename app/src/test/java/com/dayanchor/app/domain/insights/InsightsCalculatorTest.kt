package com.dayanchor.app.domain.insights

import com.dayanchor.app.data.local.FocusHistoryEntity
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class InsightsCalculatorTest {

    private fun entry(date: String, subject: String, sec: Int) = FocusHistoryEntity(
        id = "$date-$subject-$sec",
        completedAtEpochMs = 0L,
        localDateKey = date,
        subjectTag = subject,
        mode = "POMODORO",
        durationSec = sec,
        completedNormally = true,
    )

    @Test
    fun streakCountsConsecutiveLocalDaysEndingTodayOrYesterday() {
        val today = LocalDate.of(2026, 12, 8)
        val entries = listOf(
            entry("2026-12-08", "Math", 1500),
            entry("2026-12-07", "Coding", 1500),
            entry("2026-12-06", "Reading", 1200),
            entry("2026-12-04", "Math", 1500),
        )
        assertEquals(3, InsightsCalculator.computeStreakDays(entries, today))

        // If today has no session yet, streak from yesterday still counts
        val noToday = entries.drop(1)
        assertEquals(2, InsightsCalculator.computeStreakDays(noToday, today))
    }

    @Test
    fun subjectTotalsAnd7DayTrendAggregateRealHistory() {
        val today = LocalDate.of(2026, 12, 8)
        val entries = listOf(
            entry("2026-12-08", "Coding", 1800),
            entry("2026-12-08", "Math", 1200),
            entry("2026-12-06", "Coding", 900),
        )
        val subjects = InsightsCalculator.computeSubjectTotalsMinutes(entries)
        assertEquals("Coding", subjects[0].subject)
        assertEquals(45, subjects[0].minutes)
        assertEquals("Math", subjects[1].subject)
        assertEquals(20, subjects[1].minutes)

        val trend = InsightsCalculator.computeLast7DaysMinutes(entries, today)
        assertEquals(7, trend.size)
        assertEquals(50, trend.last().minutes)
        assertEquals(15, trend[4].minutes) // 2026-12-06
    }

    @Test
    fun categoryClassificationRespectsUserOverrides() {
        val overrides = mapOf("com.instagram.android" to AppCategory.PRODUCTIVE)
        assertEquals(
            AppCategory.PRODUCTIVE,
            InsightsCalculator.classifyPackage("com.instagram.android", overrides),
        )
        assertEquals(
            AppCategory.DISTRACTING,
            InsightsCalculator.classifyPackage("com.reddit.frontpage", overrides),
        )
        val breakdown = InsightsCalculator.computeCategoryBreakdown(
            listOf(
                AppUsageSummary("a", "A", 20, AppCategory.PRODUCTIVE),
                AppUsageSummary("b", "B", 15, AppCategory.DISTRACTING),
                AppUsageSummary("c", "C", 10, AppCategory.OTHER),
            ),
        )
        assertEquals(CategoryBreakdown(20, 15, 10), breakdown)
    }
}

