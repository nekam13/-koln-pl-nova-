package cz.skolnicek.app

import cz.skolnicek.app.data.model.AppSettings
import cz.skolnicek.app.data.model.AppState
import cz.skolnicek.app.data.model.Exam
import cz.skolnicek.app.data.model.Grade
import cz.skolnicek.app.data.model.SchoolPeriods
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class SchoolPeriodsTest {

    private val march = LocalDate.of(2026, 3, 2)

    @Test
    fun `legacy settings get a school year and semester break`() {
        val settings = SchoolPeriods.normalize(AppSettings(schoolYearEnd = "2026-06-30"), march)
        assertEquals("2025/2026", settings.schoolYear)
        assertEquals("2026-01-31", settings.semesterBreak)
        assertEquals(1, settings.semester)
    }

    @Test
    fun `semester follows the configured break date`() {
        assertEquals(1, SchoolPeriods.semesterFor("2026-06-30", LocalDate.of(2026, 1, 31)))
        assertEquals(2, SchoolPeriods.semesterFor("2026-06-30", LocalDate.of(2026, 2, 1)))
        assertEquals(2, SchoolPeriods.semesterFor("2026-06-30", march))
    }

    @Test
    fun `next school year moves end and semester break`() {
        val end = SchoolPeriods.nextSchoolYearEnd("2026-06-30")
        assertEquals("2027-06-30", end)
        assertEquals("2026/2027", SchoolPeriods.schoolYearFor(end))
        assertEquals("2027-01-31", SchoolPeriods.semesterBreakFor(end))
    }

    @Test
    fun `period ids and labels are stable`() {
        val settings = AppSettings(
            schoolYearEnd = "2026-06-30",
            schoolYear = "2025/2026",
            semester = 2,
            semesterBreak = "2026-01-31",
        )
        assertEquals("2025/2026-2", SchoolPeriods.periodId(settings))
        assertEquals("2025/2026 · 2. pololetí", SchoolPeriods.label(settings))
        assertEquals("2024/2025 · 1. pololetí", SchoolPeriods.periodLabel("2024/2025-1"))
    }

    @Test
    fun `normalization stamps blank grades and exams with the current period`() {
        val settings = SchoolPeriods.normalize(
            AppSettings(schoolYearEnd = "2026-06-30", semester = 2),
            march,
        )
        val state = AppState(
            settings = settings,
            grades = listOf(Grade("g", "mat", "1", 1)),
            exams = listOf(Exam("e", "Test", "", "mat", "2026-03-02")),
        ).normalized(march)

        assertEquals("2025/2026-2", state.grades.single().periodId)
        assertEquals("2025/2026-2", state.exams.single().periodId)
        assertEquals(state.grades, state.currentGrades)
        assertEquals(state.exams, state.currentExams)
    }
}
