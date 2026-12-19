package cz.skolnicek.app

import cz.skolnicek.app.data.model.Activity
import cz.skolnicek.app.data.model.AttendanceEngine
import cz.skolnicek.app.data.model.AttendanceScope
import cz.skolnicek.app.data.model.CompactKind
import cz.skolnicek.app.data.model.DemoData
import cz.skolnicek.app.data.model.Exam
import cz.skolnicek.app.data.model.Holiday
import cz.skolnicek.app.data.model.Homework
import cz.skolnicek.app.data.model.WidgetContentBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class WidgetContentTest {

    private val monday = LocalDate.of(2026, 3, 2)
    private val saturday = LocalDate.of(2026, 3, 7)
    private val sunday = LocalDate.of(2026, 3, 8)
    private val base = DemoData.create(monday)

    @Test
    fun `compact widget shows the lesson that is running now`() {
        val content = WidgetContentBuilder.compact(base, monday.atTime(8, 10))
        assertEquals(CompactKind.CURRENT, content.kind)
        assertEquals("Matematika", content.title)
        assertEquals("08:00–08:45", content.time)
        assertTrue(content.detail.contains("Nováková"))
    }

    @Test
    fun `compact widget shows the next lesson before it starts`() {
        val content = WidgetContentBuilder.compact(base, monday.atTime(8, 50))
        assertEquals(CompactKind.NEXT, content.kind)
        assertEquals("Následující hodina", content.eyebrow)
        assertEquals("Český jazyk", content.title)
        assertEquals("09:00–09:45", content.time)
    }

    @Test
    fun `compact widget switches to the next school day after lessons`() {
        val content = WidgetContentBuilder.compact(base, monday.atTime(13, 0))
        assertEquals(CompactKind.NEXT_DAY, content.kind)
        assertTrue(content.title.startsWith("Úterý"))
        assertEquals("5 hodin", content.time)
        assertTrue(content.detail.startsWith("První: Anglický jazyk"))
    }

    @Test
    fun `compact widget respects a holiday and skips to the next school day`() {
        val holiday = Holiday("Podzimní prázdniny", monday.toString(), monday.toString())
        val state = base.copy(holidays = base.holidays + holiday)
        val content = WidgetContentBuilder.compact(state, monday.atTime(9, 0))
        assertEquals(CompactKind.HOLIDAY, content.kind)
        assertEquals("Podzimní prázdniny", content.title)
        assertTrue(content.detail.startsWith("Další školní den: Úterý"))
    }

    @Test
    fun `compact widget shows a weekend state and the next school day`() {
        val saturdayContent = WidgetContentBuilder.compact(base, saturday.atTime(10, 0))
        assertEquals(CompactKind.WEEKEND, saturdayContent.kind)
        assertEquals("Víkend", saturdayContent.eyebrow)
        assertEquals("Bez výuky", saturdayContent.title)
        assertTrue(saturdayContent.detail.startsWith("Další školní den: Pondělí"))
        assertTrue(saturdayContent.detail.contains("První: Matematika"))

        val sundayContent = WidgetContentBuilder.compact(base, sunday.atTime(18, 0))
        assertEquals(CompactKind.WEEKEND, sundayContent.kind)
        assertTrue(sundayContent.detail.startsWith("Další školní den: Pondělí"))
    }

    @Test
    fun `day widget shows a concrete weekend state instead of an empty loading state`() {
        val day = WidgetContentBuilder.day(base, saturday)
        assertEquals(0, day.lessonCount)
        assertTrue(day.lessons.isEmpty())
        assertEquals("Víkend", day.emptyTitle)
        assertTrue(day.nextSchoolDetail.orEmpty().startsWith("Další školní den: Pondělí"))
    }

    @Test
    fun `summer holidays never label a holiday as the next school day`() {
        val summer = Holiday("Letní prázdniny", "2026-07-01", "2026-08-31")
        val state = base.copy(holidays = base.holidays + summer)
        val content = WidgetContentBuilder.compact(state, LocalDate.of(2026, 7, 1).atTime(9, 0))
        assertEquals(CompactKind.HOLIDAY, content.kind)
        assertTrue(content.detail.startsWith("Další školní den:"))
        assertTrue(!content.detail.contains("Volno: Letní prázdniny"))
    }

    @Test
    fun `a year without a school day shows a holiday state`() {
        val state = base.copy(holidays = listOf(Holiday("Volno", "2026-01-01", "2027-12-31")))
        val content = WidgetContentBuilder.compact(state, LocalDate.of(2026, 7, 1).atTime(9, 0))
        assertEquals(CompactKind.HOLIDAY, content.kind)
        assertTrue(content.detail.startsWith("Prázdniny"))
    }

    @Test
    fun `day widget shows the next school day during a holiday`() {
        val holiday = Holiday("Podzimní prázdniny", monday.toString(), monday.toString())
        val state = base.copy(holidays = base.holidays + holiday)
        val day = WidgetContentBuilder.day(state, monday)
        assertEquals("Podzimní prázdniny", day.holidayName)
        assertTrue(day.lessons.isEmpty())
        assertTrue(day.nextSchoolDetail.orEmpty().startsWith("Další školní den: Úterý"))
    }

    @Test
    fun `widgets stay concrete when the schedule is empty`() {
        val empty = DemoData.emptyState(monday)
        val compact = WidgetContentBuilder.compactSafe(empty, monday.atTime(9, 0))
        assertEquals(CompactKind.NEXT_DAY, compact.kind)
        assertEquals("Bez výuky", compact.time)
        assertEquals("Bez výuky", compact.detail)

        val day = WidgetContentBuilder.daySafe(empty, monday)
        assertEquals(0, day.lessonCount)
        assertTrue(day.emptyTitle == "Bez výuky")
        assertTrue(day.nextSchoolDetail.orEmpty().startsWith("Další školní den: Úterý"))
    }

    @Test
    fun `fallback widget content is never a loading state`() {
        val compact = WidgetContentBuilder.compactFallback(saturday.atTime(10, 0))
        assertEquals(CompactKind.WEEKEND, compact.kind)
        assertEquals("Bez výuky", compact.title)
        assertTrue(compact.detail.isNotBlank())

        val day = WidgetContentBuilder.dayFallback(saturday)
        assertEquals("Víkend", day.emptyTitle)
        assertTrue(day.nextSchoolDetail.orEmpty().isNotBlank())
    }

    @Test
    fun `day widget shows lessons activities and attached work`() {
        val lessonId = base.schedule.first { it.weekday == 1 }.id
        val state = base.copy(
            exams = listOf(
                Exam("exam-1", "Test z rovnic", subjectId = "mat", date = monday.toString(), lessonId = lessonId),
            ),
            homework = listOf(
                Homework("hw-1", "Pracovní list", subjectId = "mat", date = monday.toString(), lessonId = lessonId),
            ),
            activities = listOf(
                Activity("act-1", "Kroužek robotiky", 1, "15:00", "16:00", place = "Dílna"),
            ),
        )
        val day = WidgetContentBuilder.day(state, monday)
        assertEquals(5, day.lessonCount)
        assertEquals(5, day.lessons.size)
        assertEquals("Kroužek robotiky", day.activities.single().name)
        assertTrue(day.lessons.first().exams.contains("Test z rovnic"))
        assertTrue(day.lessons.first().homework.contains("Pracovní list"))
    }

    @Test
    fun `activities never change lessons or attendance`() {
        val withActivity = base.copy(
            activities = listOf(Activity("act-1", "Fotbal", 1, "17:00", "18:30")),
        )
        val day = WidgetContentBuilder.day(withActivity, monday)
        assertEquals(5, day.lessonCount)
        assertEquals(
            AttendanceEngine.summary(base, null, AttendanceScope.SCHOOL_YEAR, monday).totalLessons,
            AttendanceEngine.summary(withActivity, null, AttendanceScope.SCHOOL_YEAR, monday).totalLessons,
        )
    }
}
