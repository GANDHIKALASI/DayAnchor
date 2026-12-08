package com.dayanchor.app.domain.policy

import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale

/**
 * F06/F07: Repeating or one-time focus schedule entry.
 * [daysOfWeek] uses ISO-8601 values (1 = Monday .. 7 = Sunday).
 */
@Serializable
data class FocusSchedule(
    val id: String,
    val label: String,
    val daysOfWeek: Set<Int> = setOf(1, 2, 3, 4, 5),
    val startMinutesOfDay: Int = 9 * 60,
    val endMinutesOfDay: Int = 11 * 60,
    val enabled: Boolean = true,
    val subjectTag: String? = null,
    val snoozedUntilEpochMs: Long? = null,
)

/**
 * Pure schedule & overlap evaluator using explicit timezone rules.
 */
object ScheduleEvaluator {

    fun isScheduleActive(
        schedule: FocusSchedule,
        nowEpochMs: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Boolean {
        if (!schedule.enabled || schedule.daysOfWeek.isEmpty()) return false
        val snoozedUntil = schedule.snoozedUntilEpochMs
        if (snoozedUntil != null && nowEpochMs < snoozedUntil) return false

        val zdt = Instant.ofEpochMilli(nowEpochMs).atZone(zoneId)
        return isWithinWindow(schedule, zdt)
    }

    fun isWithinWindow(schedule: FocusSchedule, zdt: ZonedDateTime): Boolean {
        val minuteOfDay = zdt.hour * 60 + zdt.minute
        val todayIso = zdt.dayOfWeek.value

        return if (schedule.startMinutesOfDay < schedule.endMinutesOfDay) {
            todayIso in schedule.daysOfWeek &&
                minuteOfDay in schedule.startMinutesOfDay until schedule.endMinutesOfDay
        } else {
            // Overnight window (e.g. 22:00 -> 06:00)
            val yesterdayIso = zdt.minusDays(1).dayOfWeek.value
            (todayIso in schedule.daysOfWeek && minuteOfDay >= schedule.startMinutesOfDay) ||
                (yesterdayIso in schedule.daysOfWeek && minuteOfDay < schedule.endMinutesOfDay)
        }
    }

    fun findActiveSchedule(
        schedules: List<FocusSchedule>,
        nowEpochMs: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): FocusSchedule? = schedules.firstOrNull { isScheduleActive(it, nowEpochMs, zoneId) }

    fun hasOverlap(candidate: FocusSchedule, existing: List<FocusSchedule>): Boolean {
        if (!candidate.enabled) return false
        return existing.any { other ->
            if (other.id == candidate.id || !other.enabled) return@any false
            val sharedDays = candidate.daysOfWeek.intersect(other.daysOfWeek)
            if (sharedDays.isEmpty()) return@any false
            rangesOverlap(
                candidate.startMinutesOfDay,
                candidate.endMinutesOfDay,
                other.startMinutesOfDay,
                other.endMinutesOfDay,
            )
        }
    }

    private fun rangesOverlap(s1: Int, e1: Int, s2: Int, e2: Int): Boolean {
        // Normalize same-day intervals; treat overnight as [s, 1440) union [0, e)
        val segs1 = if (s1 < e1) listOf(s1 to e1) else listOf(s1 to 1440, 0 to e1)
        val segs2 = if (s2 < e2) listOf(s2 to e2) else listOf(s2 to 1440, 0 to e2)
        return segs1.any { (aStart, aEnd) ->
            segs2.any { (bStart, bEnd) -> aStart < bEnd && bStart < aEnd }
        }
    }

    fun formatMinutesOfDay(minutesOfDay: Int): String {
        val clamped = minutesOfDay.coerceIn(0, 23 * 60 + 59)
        return String.format(Locale.US, "%02d:%02d", clamped / 60, clamped % 60)
    }
}

