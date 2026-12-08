package com.dayanchor.app.domain.policy

import kotlinx.serialization.Serializable

@Serializable
data class OnboardingProfile(
    val completed: Boolean = false,
    val examName: String? = null,
    val examYear: Int? = null,
    val region: String = "India",
    val dailyGoalMinutes: Int = 120,
    val createStarterSchedule: Boolean = true,
)

data class ExamOption(
    val name: String,
    val region: String,
    val defaultSubject: String,
)

object ExamCatalog {
    val ALL_EXAMS = listOf(
        ExamOption("JEE Main / Advanced", "India", "Physics & Math"),
        ExamOption("NEET UG", "India", "Biology & Chem"),
        ExamOption("UPSC CSE", "India", "GS & Essay"),
        ExamOption("GATE", "India", "Core CS / Eng"),
        ExamOption("CAT / MBA", "India", "Quant & VARC"),
        ExamOption("SAT / ACT", "Global", "Math & Reading"),
        ExamOption("University / Semester", "Global", "Coursework"),
        ExamOption("Coding & Interviews", "Global", "Coding"),
    )

    fun search(query: String): List<ExamOption> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return ALL_EXAMS
        return ALL_EXAMS.filter {
            it.name.lowercase().contains(q) ||
                it.region.lowercase().contains(q) ||
                it.defaultSubject.lowercase().contains(q)
        }
    }
}

