package com.dayanchor.app.domain.policy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class ScheduleAndQuotaTest {

    private val utc = ZoneId.of("UTC")

    @Test
    fun sameDayScheduleActivatesInsideWindowAndRespectsSnooze() {
        // Monday 2026-12-07 09:30 UTC
        val monMorning = ZonedDateTime.of(2026, 12, 7, 9, 30, 0, 0, utc)
        val nowMs = monMorning.toInstant().toEpochMilli()

        val schedule = FocusSchedule(
            id = "sched_1",
            label = "Morning Study",
            daysOfWeek = setOf(1, 3, 5), // Mon, Wed, Fri
            startMinutesOfDay = 9 * 60,
            endMinutesOfDay = 11 * 60,
            enabled = true,
        )
        assertTrue(ScheduleEvaluator.isScheduleActive(schedule, nowMs, utc))

        val snoozed = schedule.copy(snoozedUntilEpochMs = nowMs + 15 * 60_000L)
        assertFalse(ScheduleEvaluator.isScheduleActive(snoozed, nowMs, utc))
        assertTrue(ScheduleEvaluator.isScheduleActive(snoozed, nowMs + 16 * 60_000L, utc))

        // Tuesday 09:30 UTC -> inactive
        val tueMorningMs = monMorning.plusDays(1).toInstant().toEpochMilli()
        assertFalse(ScheduleEvaluator.isScheduleActive(schedule, tueMorningMs, utc))
    }

    @Test
    fun overnightScheduleMatchesAcrossMidnight() {
        val lateNight = ZonedDateTime.of(2026, 12, 7, 23, 30, 0, 0, utc) // Monday 23:30
        val earlyNextDay = ZonedDateTime.of(2026, 12, 8, 5, 15, 0, 0, utc) // Tuesday 05:15
        val schedule = FocusSchedule(
            id = "night",
            label = "Night Wind-Down",
            daysOfWeek = setOf(1), // Monday night -> Tuesday 06:00
            startMinutesOfDay = 22 * 60,
            endMinutesOfDay = 6 * 60,
            enabled = true,
        )
        assertTrue(ScheduleEvaluator.isScheduleActive(schedule, lateNight.toInstant().toEpochMilli(), utc))
        assertTrue(ScheduleEvaluator.isScheduleActive(schedule, earlyNextDay.toInstant().toEpochMilli(), utc))
        assertNotNull(ScheduleEvaluator.findActiveSchedule(listOf(schedule), earlyNextDay.toInstant().toEpochMilli(), utc))
    }

    @Test
    fun overlapDetectionFlagsConflictingWeekdayWindows() {
        val existing = listOf(
            FocusSchedule(
                id = "s1",
                label = "Morning",
                daysOfWeek = setOf(1, 2),
                startMinutesOfDay = 9 * 60,
                endMinutesOfDay = 11 * 60,
            ),
        )
        val overlapping = FocusSchedule(
            id = "s2",
            label = "Midday",
            daysOfWeek = setOf(2, 3),
            startMinutesOfDay = 10 * 60,
            endMinutesOfDay = 12 * 60,
        )
        val disjoint = overlapping.copy(id = "s3", startMinutesOfDay = 11 * 60, endMinutesOfDay = 13 * 60)
        assertTrue(ScheduleEvaluator.hasOverlap(overlapping, existing))
        assertFalse(ScheduleEvaluator.hasOverlap(disjoint, existing))
        assertNull(ScheduleEvaluator.findActiveSchedule(emptyList(), 0L, utc))
        assertEquals("09:05", ScheduleEvaluator.formatMinutesOfDay(9 * 60 + 5))
    }
}

