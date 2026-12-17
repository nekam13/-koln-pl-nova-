package cz.skolnicek.app

import cz.skolnicek.app.data.model.AttendanceEngine
import cz.skolnicek.app.data.model.AttendanceRecord
import cz.skolnicek.app.data.model.AttendanceScope
import cz.skolnicek.app.data.model.AttendanceStatus
import cz.skolnicek.app.data.model.DemoData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class AttendanceEngineTest {

    private val monday = LocalDate.of(2026, 3, 2)

    @Test
    fun `summary counts lessons and full absences from the schedule`() {
        val state = DemoData.create(monday)
        val summary = AttendanceEngine.summary(state, null, AttendanceScope.SEMESTER, monday)
        assertTrue(summary.totalLessons > 0)
        assertTrue(summary.missed > 0)
        assertTrue(summary.percent > 0.0)
        assertTrue(summary.hasData)
        assertTrue(summary.records.isNotEmpty())
    }

    @Test
    fun `planned future absence is reported separately`() {
        val base = DemoData.create(monday)
        val lesson = base.schedule.first()
        val future = monday.plusDays(7)
        val record = AttendanceRecord(
            id = "planned-1",
            date = future.toString(),
            subjectId = lesson.subjectId,
            lessonId = lesson.id,
            slot = lesson.slot,
            status = AttendanceStatus.ABSENT,
            planned = true,
            note = "Lékař",
            schoolYear = base.settings.schoolYear,
        )
        val before = AttendanceEngine.summary(base, null, AttendanceScope.SCHOOL_YEAR, monday).missed
        val state = base.copy(attendance = base.attendance + record)
        val summary = AttendanceEngine.summary(state, null, AttendanceScope.SCHOOL_YEAR, monday)
        assertEquals(1, summary.planned)
        assertEquals(before, summary.missed)
    }

    @Test
    fun `subject filter only counts its lessons`() {
        val state = DemoData.create(monday)
        val summary = AttendanceEngine.summary(state, "mat", AttendanceScope.SEMESTER, monday)
        assertTrue(summary.totalLessons > 0)
        assertTrue(summary.records.all { it.subjectId == "mat" })
    }

    @Test
    fun `attendance actions appear only after the lesson ends`() {
        val date = LocalDate.of(2026, 3, 2)
        assertFalse(AttendanceEngine.hasEnded(date, "08:45", LocalDateTime.of(2026, 3, 2, 8, 44)))
        assertTrue(AttendanceEngine.hasEnded(date, "08:45", LocalDateTime.of(2026, 3, 2, 8, 45)))
        assertTrue(AttendanceEngine.hasEnded(date, "08:45", LocalDateTime.of(2026, 3, 2, 9, 0)))
        assertTrue(AttendanceEngine.hasEnded(date.minusDays(1), "08:45", LocalDateTime.of(2026, 3, 2, 7, 0)))
        assertFalse(AttendanceEngine.hasEnded(date.plusDays(1), "08:45", LocalDateTime.of(2026, 3, 2, 23, 59)))
        assertFalse(AttendanceEngine.hasEnded(date, "neplatný čas", LocalDateTime.of(2026, 3, 2, 23, 59)))
    }

    @Test
    fun `heatmap marks weekend as no school`() {
        val state = DemoData.create(monday)
        val saturday = LocalDate.of(2026, 2, 28)
        val day = AttendanceEngine.day(state, saturday, null, state.currentAttendance, monday)
        assertEquals("Bez výuky", day.status.label)
        assertFalse(day.lessons > 0)
    }
}
