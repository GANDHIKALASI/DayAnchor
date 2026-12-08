package com.dayanchor.app.domain.policy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingModelsTest {

    @Test
    fun examCatalogSearchMatchesByNameRegionAndSubject() {
        val jee = ExamCatalog.search("jee")
        assertEquals(1, jee.size)
        assertEquals("JEE Main / Advanced", jee.first().name)

        val global = ExamCatalog.search("global")
        assertTrue(global.any { it.name == "SAT / ACT" })
        assertTrue(global.all { it.region == "Global" })

        assertEquals(ExamCatalog.ALL_EXAMS.size, ExamCatalog.search("").size)
    }
}

