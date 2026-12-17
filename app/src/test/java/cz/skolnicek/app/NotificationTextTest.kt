package cz.skolnicek.app

import cz.skolnicek.app.data.model.DemoData
import cz.skolnicek.app.data.model.ScheduleEngine
import cz.skolnicek.app.notify.NotificationText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class NotificationTextTest {

    private val monday = LocalDate.of(2026, 3, 2)

    @Test
    fun `lesson notification includes exam and homework context`() {
        val state = DemoData.create(monday)
        val date = LocalDate.parse(state.exams.single().date)
        val lesson = ScheduleEngine.attachExams(state, date).single().lesson!!
        val message = NotificationText.lesson(state, date, lesson)

        assertTrue(message.title.contains("písemka", ignoreCase = true))
        assertTrue(message.body.contains("Hodně štěstí!"))
        assertTrue(message.body.contains("Domácí úkol"))
        assertTrue(message.body.contains(ScheduleEngine.lessonRange(state, date, lesson)))
    }

    @Test
    fun `exam reminders are friendly and include the date`() {
        val state = DemoData.create(monday)
        val exam = state.exams.single()
        val eve = NotificationText.examEve(state, exam)
        val weekend = NotificationText.examWeekend(state, exam)

        assertEquals("Zítra píšeš písemku", eve.title)
        assertTrue(eve.body.contains("Hodně štěstí!"))
        assertTrue(eve.body.contains("4. 3. 2026"))
        assertTrue(weekend.body.contains("Hodně štěstí!"))
    }
}
