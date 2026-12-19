package cz.skolnicek.app

import cz.skolnicek.app.data.model.AppState
import cz.skolnicek.app.data.model.DayException
import cz.skolnicek.app.data.model.DemoData
import cz.skolnicek.app.data.model.Exam
import cz.skolnicek.app.data.model.Holiday
import cz.skolnicek.app.data.model.LessonChange
import cz.skolnicek.app.data.model.ResolvedLesson
import cz.skolnicek.app.data.model.ScheduleEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ScheduleEngineTest {

    private val monday = LocalDate.of(2026, 3, 2)

    @Test
    fun `regular school day returns lessons`() {
        val state = DemoData.create(monday)
        val day = ScheduleEngine.scheduleForDate(state, monday)
        assertNull(day.holiday)
        assertEquals(5, day.lessons.size)
    }

    @Test
    fun `weekend has no lessons`() {
        val state = DemoData.create(monday)
        val day = ScheduleEngine.scheduleForDate(state, LocalDate.of(2026, 3, 7))
        assertTrue(day.lessons.isEmpty())
    }

    @Test
    fun `holiday hides the whole day`() {
        val state = DemoData.create(monday).copy(
            holidays = listOf(Holiday("Jarní prázdniny", "2026-03-02", "2026-03-05")),
        )
        val day = ScheduleEngine.scheduleForDate(state, LocalDate.of(2026, 3, 3))
        assertEquals("Jarní prázdniny", day.holiday?.name)
    }

    @Test
    fun `overlapping holiday prefers school vacation over a single state holiday`() {
        val state = AppState(
            holidays = listOf(
                Holiday("Den vzniku samostatného československého státu", "2026-10-28", "2026-10-28"),
                Holiday("Podzimní prázdniny", "2026-10-29", "2026-10-30"),
            ),
        )
        val day = ScheduleEngine.scheduleForDate(state, LocalDate.parse("2026-10-29"))
        assertEquals("Podzimní prázdniny", day.holiday?.name)
        assertTrue(day.lessons.isEmpty())
    }

    @Test
    fun `substitution changes only the given day`() {
        val base = DemoData.create(monday)
        val target = base.schedule.first { it.weekday == 1 }
        val state = base.copy(
            exceptions = listOf(
                DayException(
                    "2026-03-02",
                    listOf(LessonChange(sourceId = target.id, teacher = "Zástup", room = "301")),
                ),
            ),
        )
        val changed = ScheduleEngine.scheduleForDate(state, monday).lessons
            .first { it.sourceId == target.id }
        assertEquals("Zástup", changed.teacher)
        assertEquals("301", changed.room)
        assertTrue(changed.changed)

        val untouched = ScheduleEngine.scheduleForDate(state, LocalDate.of(2026, 3, 9)).lessons
            .first { it.sourceId == target.id }
        assertEquals(target.teacher, untouched.teacher)
        assertFalse(untouched.changed)
    }

    @Test
    fun `extra lesson is added to the day`() {
        val state = DemoData.create(monday).copy(
            exceptions = listOf(
                DayException(
                    "2026-03-02",
                    listOf(
                        LessonChange(
                            id = "extra-1",
                            extra = true,
                            subjectId = "inf",
                            slot = 6,
                            start = "12:00",
                            end = "12:45",
                            teacher = "Novotný",
                            room = "Laboratoř",
                        ),
                    ),
                ),
            ),
        )
        val extra = ScheduleEngine.scheduleForDate(state, monday).lessons.first { it.id == "extra-1" }
        assertTrue(extra.extra)
        assertTrue(extra.changed)
        assertEquals("Laboratoř", extra.room)
    }

    @Test
    fun `dropped lesson stays visible and exam falls back to another lesson of the subject`() {
        val base = DemoData.create(monday)
        val lesson = base.schedule.first { it.weekday == 1 }
        val state = base.copy(
            exceptions = listOf(
                DayException("2026-03-02", listOf(LessonChange(sourceId = lesson.id, dropped = true))),
            ),
            exams = listOf(
                Exam("exam-1", "Kontrola", "", lesson.subjectId, "2026-03-02", lesson.id),
            ),
        )
        val resolved = ScheduleEngine.scheduleForDate(state, monday).lessons.first { it.sourceId == lesson.id }
        assertTrue(resolved.dropped)
        val attached = ScheduleEngine.attachExams(state, monday).single().lesson
        assertNotNull(attached)
        assertTrue(attached?.sourceId != lesson.id)
        assertFalse(attached?.dropped ?: true)
    }

    @Test
    fun `double lesson is grouped and the break is hidden`() {
        val first = ResolvedLesson("a", "a", "mat", 1, "Nováková", "204", "08:00", "08:45")
        val second = ResolvedLesson("b", "b", "mat", 2, "Nováková", "204", "08:55", "09:40")
        val third = ResolvedLesson("c", "c", "ces", 3, "Svoboda", "108", "09:50", "10:35")
        val groups = ScheduleEngine.groupLessons(listOf(first, second, third))
        assertEquals(2, groups.size)
        assertTrue(groups[0].combined)
        assertEquals("09:40", groups[0].end)
        assertEquals(listOf("a", "b"), groups[0].combinedIds)
        assertFalse(groups[1].combined)
    }

    @Test
    fun `zero period combines with the first period`() {
        val first = ResolvedLesson("a", "a", "mat", 0, "Nováková", "204", "07:00", "07:45")
        val second = ResolvedLesson("b", "b", "mat", 1, "Nováková", "204", "07:55", "08:40")
        val groups = ScheduleEngine.groupLessons(listOf(first, second))
        assertEquals(1, groups.size)
        assertTrue(groups.single().combined)
        assertEquals(1, groups.single().secondSlot)
        assertEquals("08:40", groups.single().end)
    }

    @Test
    fun `lessons with a different teacher are not combined`() {
        val first = ResolvedLesson("a", "a", "mat", 1, "Nováková", "204", "08:00", "08:45")
        val second = ResolvedLesson("b", "b", "mat", 2, "Zástup", "204", "08:55", "09:40")
        assertEquals(2, ScheduleEngine.groupLessons(listOf(first, second)).size)
    }

    @Test
    fun `double lesson range covers both periods`() {
        val state = DemoData.create(monday)
        val date = LocalDate.of(2026, 3, 4)
        val math = ScheduleEngine.scheduleForDate(state, date).lessons
            .filter { it.subjectId == "mat" }
        assertEquals(2, math.size)
        assertEquals(
            "${math.first().start}–${math.last().end}",
            ScheduleEngine.lessonRange(state, date, math.first()),
        )
        assertEquals(1, ScheduleEngine.lessonChoices(state, date, "mat").size)
        assertTrue(ScheduleEngine.lessonChoices(state, date, "mat").single().label.startsWith("H3–H4"))
    }

    @Test
    fun `lesson choices distinguish two separate lessons of the same subject`() {
        val state = DemoData.create(monday).copy(
            schedule = listOf(
                cz.skolnicek.app.data.model.Lesson("a", 1, 1, "mat", "Nováková", "204", "08:00", "08:45"),
                cz.skolnicek.app.data.model.Lesson("b", 1, 2, "mat", "Zástup", "301", "08:55", "09:40"),
            ),
            exceptions = emptyList(),
        )
        val choices = ScheduleEngine.lessonChoices(state, monday, "mat")
        assertEquals(2, choices.size)
        assertTrue(choices[0].label.contains("Nováková").not())
        assertTrue(choices[0].label.contains("H1"))
        assertTrue(choices[1].label.contains("H2"))
    }

    @Test
    fun `homework attaches to the selected lesson`() {
        val state = DemoData.create(monday)
        val date = LocalDate.of(2026, 3, 4)
        val attached = ScheduleEngine.attachHomework(state, date).single()
        assertNotNull(attached.lesson)
        assertEquals("mat", attached.lesson?.subjectId)
    }

    @Test
    fun `exam attaches to a lesson of the same subject`() {
        val state = DemoData.create(monday)
        val exam = state.exams.single()
        val attached = ScheduleEngine.attachExams(state, LocalDate.parse(exam.date)).single()
        assertNotNull(attached.lesson)
        assertEquals(exam.subjectId, attached.lesson?.subjectId)
    }

    @Test
    fun `exam without a matching lesson stays unbound`() {
        val state = DemoData.create(monday).copy(
            exams = listOf(Exam("e", "Test", "", "fyz", "2026-03-07")),
        )
        val attached = ScheduleEngine.attachExams(state, LocalDate.of(2026, 3, 7)).single()
        assertNull(attached.lesson)
    }

    @Test
    fun `base schedule ignores holidays for the normal view`() {
        val state = DemoData.create(monday).copy(
            holidays = listOf(Holiday("Volno", "2026-03-02", "2026-03-02")),
        )
        assertEquals(5, ScheduleEngine.baseLessons(state, 1).size)
        assertTrue(ScheduleEngine.scheduleForDate(state, monday).lessons.isEmpty())
    }

    @Test
    fun `czech date helpers are stable`() {
        assertEquals("pondělí 2. března", ScheduleEngine.weekdayAndDate(monday))
        assertEquals("čtvrtek 17. prosince", ScheduleEngine.weekdayAndDate(LocalDate.of(2026, 12, 17)))
        assertEquals(monday, ScheduleEngine.weekStart(LocalDate.of(2026, 3, 5)))
        assertEquals(7, ScheduleEngine.weekDates(monday).size)
    }
}
