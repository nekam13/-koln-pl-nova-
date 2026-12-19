package cz.skolnicek.app

import cz.skolnicek.app.data.model.Grade
import cz.skolnicek.app.data.model.Grades
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GradesTest {

    @Test
    fun `minus means half a grade more`() {
        assertEquals(2.5, Grades.gradeNumber("2-"), 0.0001)
        assertEquals(2.0, Grades.gradeNumber("2"), 0.0001)
        assertEquals(5.0, Grades.gradeNumber("5"), 0.0001)
        assertEquals(0.0, Grades.gradeNumber("neplatná"), 0.0001)
    }

    @Test
    fun `weighted average respects weights`() {
        val grades = listOf(
            Grade("1", "mat", "1-", 2, false, ""),
            Grade("2", "mat", "3", 2, false, ""),
        )
        assertEquals(2.25, Grades.weightedAverage(grades)!!, 0.0001)
        assertEquals(null, Grades.weightedAverage(emptyList()))
    }

    @Test
    fun `starred grade does not enter the average`() {
        val grades = listOf(
            Grade("1", "mat", "1", 1, false, ""),
            Grade("2", "mat", "5", 1, true, ""),
        )
        assertEquals(1.0, Grades.weightedAverage(grades)!!, 0.0001)
        assertEquals(
            3.0,
            Grades.simulatedAverage(
                grades,
                listOf(cz.skolnicek.app.data.model.SimulatedGrade("5", 1)),
            )!!,
            0.0001,
        )
    }

    @Test
    fun `average is rounded to two decimals`() {
        val grades = listOf(
            Grade("1", "mat", "1", 1, false, ""),
            Grade("2", "mat", "1", 1, false, ""),
            Grade("3", "mat", "2", 1, false, ""),
        )
        assertEquals(1.33, Grades.weightedAverage(grades)!!, 0.0001)
    }

    @Test
    fun `zero weight yields no average`() {
        assertNull(Grades.weightedAverage(listOf(Grade("1", "mat", "1", 0, false, ""))))
    }

    @Test
    fun `czech formatting uses comma`() {
        assertEquals("2,25", Grades.formatAverage(2.25))
        assertEquals("—", Grades.formatAverage(null))
    }
}
