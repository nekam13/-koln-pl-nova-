package cz.skolnicek.app

import cz.skolnicek.app.data.model.Grade
import cz.skolnicek.app.data.model.GradeAnalytics
import cz.skolnicek.app.data.model.Grades
import cz.skolnicek.app.data.model.SimulatedGrade
import cz.skolnicek.app.data.model.TrendPeriod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class GradeAnalyticsTest {

    private val today = LocalDate.of(2026, 3, 9)

    @Test
    fun `weekly trend has eight buckets and keeps the latest average`() {
        val grades = listOf(
            Grade("1", "mat", "1", 1, false, "2026-03-09"),
            Grade("2", "mat", "2", 1, false, "2026-03-02"),
        )
        val buckets = GradeAnalytics.trend(grades, TrendPeriod.WEEK, today)
        assertEquals(8, buckets.size)
        assertEquals(1.0, buckets.last().average!!, 0.0001)
        assertEquals(1, buckets.last().count)
    }

    @Test
    fun `monthly trend filters by subject`() {
        val grades = listOf(
            Grade("1", "mat", "1", 1, false, "2026-03-09"),
            Grade("2", "ces", "3", 1, false, "2026-03-09"),
        )
        val buckets = GradeAnalytics.trend(grades, TrendPeriod.MONTH, today, "ces")
        assertEquals(3.0, buckets.last().average!!, 0.0001)
    }

    @Test
    fun `simulated average combines real and trial grades`() {
        val real = listOf(Grade("1", "mat", "1", 1, false, ""))
        val simulated = listOf(SimulatedGrade("5", 1))
        assertEquals(3.0, Grades.simulatedAverage(real, simulated)!!, 0.0001)
        assertNull(Grades.simulatedAverage(emptyList(), emptyList()))
        assertNotNull(Grades.simulatedAverage(real, emptyList()))
    }
}
