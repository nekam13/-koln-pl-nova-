package cz.skolnicek.app

import cz.skolnicek.app.data.model.DemoData
import cz.skolnicek.app.data.model.Grades
import cz.skolnicek.app.data.model.ScheduleEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DemoDataTest {

    private val monday = LocalDate.of(2026, 3, 2)

    @Test
    fun `demo contains subjects and a full week`() {
        val state = DemoData.create(monday)
        assertEquals(6, state.subjects.size)
        assertEquals(24, state.schedule.size)
        assertEquals(4, state.grades.size)
        assertEquals(1, state.exams.size)
        assertEquals(1, state.homework.size)
        assertEquals(10, state.settings.bells.size)
        assertEquals("2026-06-30", state.settings.schoolYearEnd)
        assertEquals("2025/2026", state.settings.schoolYear)
        assertEquals("2026-01-31", state.settings.semesterBreak)
        assertEquals(2, state.settings.semester)
        assertEquals(state.periodId, state.grades.first().periodId)
    }

    @Test
    fun `demo exam is bound to a real lesson`() {
        val state = DemoData.create(monday)
        val exam = state.exams.single()
        val date = LocalDate.parse(exam.date)
        val attached = ScheduleEngine.attachExams(state, date).single()
        assertNotNull(attached.lesson)
        assertEquals(exam.lessonId, attached.lesson?.sourceId)
    }

    @Test
    fun `demo homework is bound to a real lesson`() {
        val state = DemoData.create(monday)
        val homework = state.homework.single()
        val date = LocalDate.parse(homework.date)
        val attached = ScheduleEngine.attachHomework(state, date).single()
        assertNotNull(attached.lesson)
        assertEquals(homework.lessonId, attached.lesson?.sourceId)
    }

    @Test
    fun `demo substitution applies to the next school day`() {
        val state = DemoData.create(monday)
        val exception = state.exceptions.single()
        assertEquals("2026-03-02", exception.date)
        val lesson = ScheduleEngine.scheduleForDate(state, monday).lessons
            .first { it.note == "Praktické cvičení" }
        assertEquals("Novotný", lesson.teacher)
        assertEquals("Laboratoř", lesson.room)
    }

    @Test
    fun `demo grades have a weighted average`() {
        val state = DemoData.create(monday)
        val average = Grades.weightedAverage(state.grades)
        assertNotNull(average)
        assertTrue(average!! > 1.0 && average < 3.0)
    }

    @Test
    fun `demo exam date is the next monday`() {
        assertEquals(LocalDate.of(2026, 3, 4), DemoData.nextExamDate(monday))
        assertEquals(LocalDate.of(2026, 3, 9), DemoData.nextExamDate(LocalDate.of(2026, 3, 3)))
        assertEquals(LocalDate.of(2026, 3, 9), DemoData.nextExamDate(LocalDate.of(2026, 3, 8)))
    }

    @Test
    fun `school year end rolls over in july`() {
        assertEquals("2026-06-30", DemoData.schoolYearEnd(LocalDate.of(2026, 6, 30)))
        assertEquals("2027-06-30", DemoData.schoolYearEnd(LocalDate.of(2026, 7, 1)))
    }

    @Test
    fun `empty state has bells and a school year end`() {
        val empty = DemoData.emptyState(monday)
        assertTrue(empty.isEmpty)
        assertEquals(10, empty.settings.bells.size)
        assertEquals("2026-06-30", empty.settings.schoolYearEnd)
        assertEquals("2025/2026", empty.settings.schoolYear)
        assertEquals("2026-01-31", empty.settings.semesterBreak)
    }
}
