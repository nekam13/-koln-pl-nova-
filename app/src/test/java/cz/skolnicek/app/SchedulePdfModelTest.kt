package cz.skolnicek.app

import cz.skolnicek.app.data.model.AppSettings
import cz.skolnicek.app.data.model.AppState
import cz.skolnicek.app.data.model.Bell
import cz.skolnicek.app.data.model.DayException
import cz.skolnicek.app.data.model.Holiday
import cz.skolnicek.app.data.model.Lesson
import cz.skolnicek.app.data.model.LessonChange
import cz.skolnicek.app.data.model.Subject
import cz.skolnicek.app.pdf.SchedulePdfModel
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SchedulePdfModelTest {

    private val monday = LocalDate.of(2026, 3, 2)

    private val state = AppState(
        subjects = listOf(
            Subject("mat", "Matematika", "M"),
            Subject("ces", "Český jazyk", "ČJ"),
        ),
        schedule = listOf(
            Lesson("h0", 1, 0, "mat", "Nováková", "204", "07:00", "07:45"),
            Lesson("h1", 1, 1, "ces", "Svoboda", "108", "08:00", "08:45"),
            Lesson("h2", 1, 2, "ces", "Svoboda", "108", "08:55", "09:40"),
            Lesson("h3", 3, 1, "mat", "Nováková", "204", "08:00", "08:45"),
            Lesson("h4", 4, 1, "mat", "Nováková", "204", "08:00", "08:45"),
        ),
        holidays = listOf(Holiday("Jarní prázdniny", "2026-03-03", "2026-03-03")),
        exceptions = listOf(
            DayException(
                date = "2026-03-04",
                lessons = listOf(LessonChange(sourceId = "h3", teacher = "Zástup", room = "301")),
            ),
            DayException(
                date = "2026-03-05",
                lessons = listOf(LessonChange(sourceId = "h4", dropped = true)),
            ),
        ),
        settings = AppSettings(
            schoolYear = "2025/2026",
            semester = 2,
            bells = listOf(
                Bell(0, "07:00", "07:45"),
                Bell(1, "08:00", "08:45"),
                Bell(2, "08:55", "09:40"),
            ),
        ),
    )

    @Test
    fun `sestavi pet dni a mrizku vcetne nulte hodiny`() {
        val document = SchedulePdfModel.build(state, monday)

        assertEquals("2026-03-02", document.weekStartIso)
        assertEquals("2026-03-06", document.weekEndIso)
        assertEquals(5, document.days.size)
        assertEquals(listOf("H0", "H1", "H2"), document.rows.map { it.label })
        assertEquals("07:00–07:45", document.rows.first().time)
        assertEquals("2025/2026", document.schoolYear)
        assertTrue(document.weekLabel.contains("2026"))
    }

    @Test
    fun `spoji navazujici hodiny a zachova suplovani i odpadlou hodinu`() {
        val document = SchedulePdfModel.build(state, monday)
        val mondayGroups = document.days[0].groups

        assertEquals(2, mondayGroups.size)
        val combined = mondayGroups.first { it.subjectId == "ces" }
        assertEquals(2, combined.endSlot)
        assertEquals("09:40", combined.end)
        assertEquals(0, mondayGroups.first { it.subjectId == "mat" }.slot)

        val changed = document.days[2].groups.single()
        assertTrue(changed.changed)
        assertEquals("Zástup", changed.teacher)

        val dropped = document.days[3].groups.single()
        assertTrue(dropped.dropped)
        assertFalse(dropped.background == dropped.foreground)
    }

    @Test
    fun `volno ma vlastni den bez hodin a legenda je bez duplicit`() {
        val document = SchedulePdfModel.build(state, monday)

        assertEquals("Jarní prázdniny", document.days[1].holiday)
        assertTrue(document.days[1].groups.isEmpty())
        assertEquals(listOf("Český jazyk", "Matematika"), document.legend.map { it.name })
    }
}
