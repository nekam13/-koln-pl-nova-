package cz.skolnicek.app

import cz.skolnicek.app.data.model.Activity
import cz.skolnicek.app.data.model.ActivityIcon
import cz.skolnicek.app.data.model.AttendanceEngine
import cz.skolnicek.app.data.model.AttendanceScope
import cz.skolnicek.app.data.model.DemoData
import cz.skolnicek.app.data.model.ScheduleEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ActivityTest {

    private val monday = LocalDate.of(2026, 3, 2)

    private fun activity(
        weekday: Int = 1,
        date: String = "",
    ) = Activity(
        id = "act-1",
        name = "Fotbal",
        weekday = weekday,
        start = "17:00",
        end = "18:30",
        place = "Hřiště",
        color = 150,
        icon = ActivityIcon.SPORT,
        date = date,
    )

    @Test
    fun `weekly activity appears on its weekday only`() {
        val state = DemoData.create(monday).copy(activities = listOf(activity(weekday = 1)))
        assertTrue(ScheduleEngine.activitiesForDate(state, monday).isNotEmpty())
        assertTrue(ScheduleEngine.activitiesForDate(state, monday.plusDays(1)).isEmpty())
    }

    @Test
    fun `one-off activity appears on its date only`() {
        val state = DemoData.create(monday).copy(activities = listOf(activity(weekday = 5, date = monday.toString())))
        assertTrue(ScheduleEngine.activitiesForDate(state, monday).isNotEmpty())
        assertTrue(ScheduleEngine.activitiesForDate(state, monday.plusWeeks(1)).isEmpty())
    }

    @Test
    fun `activities never change lessons or attendance`() {
        val base = DemoData.create(monday)
        val withActivities = base.copy(
            activities = listOf(
                activity(weekday = 1),
                activity(weekday = 2),
                activity(weekday = 3),
            ),
        )
        assertEquals(
            ScheduleEngine.lessonsForDate(base, monday).size,
            ScheduleEngine.lessonsForDate(withActivities, monday).size,
        )
        val before = AttendanceEngine.summary(base, null, AttendanceScope.SCHOOL_YEAR, monday)
        val after = AttendanceEngine.summary(withActivities, null, AttendanceScope.SCHOOL_YEAR, monday)
        assertEquals(before.totalLessons, after.totalLessons)
        assertEquals(before.missed, after.missed)
        assertEquals(before.percent, after.percent, 0.0001)
    }

    @Test
    fun `activities are sorted by start time`() {
        val late = activity(weekday = 1).copy(id = "late", name = "Kroužek", start = "18:00", end = "19:00")
        val early = activity(weekday = 1).copy(id = "early", name = "ZUŠ", start = "15:00", end = "16:00")
        val state = DemoData.create(monday).copy(activities = listOf(late, early))
        val result = ScheduleEngine.activitiesForDate(state, monday)
        assertEquals(listOf("ZUŠ", "Kroužek"), result.map { it.name })
        assertFalse(result.any { it.name.isBlank() })
    }
}
