package com.dayanchor.app.domain.insights

import com.dayanchor.app.data.local.FocusHistoryEntity
import kotlinx.serialization.Serializable
import java.time.LocalDate

@Serializable
enum class AppCategory(val label: String) {
    PRODUCTIVE("Productive"),
    DISTRACTING("Distracting"),
    OTHER("Other"),
}

data class AppUsageSummary(
    val packageName: String,
    val appLabel: String,
    val minutesToday: Int,
    val category: AppCategory,
)

data class CategoryBreakdown(
    val productiveMinutes: Int = 0,
    val distractingMinutes: Int = 0,
    val otherMinutes: Int = 0,
)

data class DayFocusTotal(
    val dateKey: String,
    val shortLabel: String,
    val minutes: Int,
)

data class SubjectFocusTotal(
    val subject: String,
    val minutes: Int,
)

object InsightsCalculator {

    private val DEFAULT_DISTRACTING_PACKAGES = setOf(
        "com.instagram.android",
        "com.zhiliaoapp.musically",
        "com.ss.android.ugc.trill",
        "com.snapchat.android",
        "com.facebook.katana",
        "com.reddit.frontpage",
        "com.twitter.android",
    )

    private val DEFAULT_PRODUCTIVE_PACKAGES = setOf(
        "com.dayanchor.app",
        "com.google.android.apps.docs",
        "com.microsoft.office.word",
        "notion.id",
        "com.duolingo",
        "org.khanacademy.android",
    )

    fun classifyPackage(
        packageName: String,
        overrides: Map<String, AppCategory>,
    ): AppCategory {
        overrides[packageName]?.let { return it }
        return when (packageName) {
            in DEFAULT_DISTRACTING_PACKAGES -> AppCategory.DISTRACTING
            in DEFAULT_PRODUCTIVE_PACKAGES -> AppCategory.PRODUCTIVE
            else -> AppCategory.OTHER
        }
    }

    fun computeCategoryBreakdown(items: List<AppUsageSummary>): CategoryBreakdown {
        var prod = 0
        var dist = 0
        var other = 0
        for (item in items) {
            when (item.category) {
                AppCategory.PRODUCTIVE -> prod += item.minutesToday
                AppCategory.DISTRACTING -> dist += item.minutesToday
                AppCategory.OTHER -> other += item.minutesToday
            }
        }
        return CategoryBreakdown(prod, dist, other)
    }

    /**
     * Consecutive local days with at least 1 saved focus session, ending today
     * (or yesterday if today has no sessions yet).
     */
    fun computeStreakDays(
        entries: List<FocusHistoryEntity>,
        today: LocalDate,
    ): Int {
        val activeDates = entries
            .filter { it.durationSec > 0 }
            .mapNotNull { runCatching { LocalDate.parse(it.localDateKey) }.getOrNull() }
            .toSet()

        if (activeDates.isEmpty()) return 0

        var cursor = if (today in activeDates) today else today.minusDays(1)
        if (cursor !in activeDates) return 0

        var streak = 0
        while (cursor in activeDates) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    fun computeSubjectTotalsMinutes(entries: List<FocusHistoryEntity>): List<SubjectFocusTotal> {
        val grouped = HashMap<String, Int>()
        for (entry in entries) {
            grouped[entry.subjectTag] = (grouped[entry.subjectTag] ?: 0) + entry.durationSec
        }
        return grouped.entries
            .map { (subject, sec) -> SubjectFocusTotal(subject, sec / 60) }
            .sortedByDescending { it.minutes }
    }

    fun computeLast7DaysMinutes(
        entries: List<FocusHistoryEntity>,
        today: LocalDate,
    ): List<DayFocusTotal> {
        val byDate = HashMap<String, Int>()
        for (entry in entries) {
            byDate[entry.localDateKey] = (byDate[entry.localDateKey] ?: 0) + entry.durationSec
        }
        return (6 downTo 0).map { offset ->
            val day = today.minusDays(offset.toLong())
            val key = day.toString()
            val shortDay = day.dayOfWeek.name.take(3).lowercase().replaceFirstChar { it.uppercase() }
            DayFocusTotal(
                dateKey = key,
                shortLabel = shortDay,
                minutes = (byDate[key] ?: 0) / 60,
            )
        }
    }
}

