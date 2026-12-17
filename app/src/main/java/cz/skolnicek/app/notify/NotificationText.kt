package cz.skolnicek.app.notify

import cz.skolnicek.app.data.model.AppState
import cz.skolnicek.app.data.model.Exam
import cz.skolnicek.app.data.model.ResolvedLesson
import cz.skolnicek.app.data.model.ScheduleEngine
import java.time.LocalDate

/** Lidské texty upozornění. Drží se mimo WorkManager, aby šly snadno testovat. */
object NotificationText {

    data class Message(val title: String, val body: String)

    fun lesson(state: AppState, date: LocalDate, lesson: ResolvedLesson): Message {
        val subject = state.subjectName(lesson.subjectId)
        val range = ScheduleEngine.lessonRange(state, date, lesson)
        val room = lesson.room.ifBlank { "bez místnosti" }
        val exams = ScheduleEngine.attachExams(state, date)
            .filter { attached ->
                attached.lesson?.let { it.id == lesson.id || it.sourceId == lesson.sourceId } == true
            }
        val homework = ScheduleEngine.attachHomework(state, date)
            .filter { attached ->
                !attached.homework.done &&
                    attached.lesson?.let { it.id == lesson.id || it.sourceId == lesson.sourceId } == true
            }

        val title = if (exams.isNotEmpty()) {
            "Za chvíli písemka: $subject"
        } else {
            "Za chvíli začíná $subject"
        }
        val lines = mutableListOf("$range · $room")
        exams.forEach { lines += "Písemka: ${it.exam.title}. Hodně štěstí!" }
        homework.forEach { attached ->
            val description = attached.homework.description.takeIf { it.isNotBlank() }?.let { " – $it" }.orEmpty()
            lines += "Domácí úkol: ${attached.homework.title}$description"
        }
        return Message(title, lines.joinToString("\n"))
    }

    fun examEve(state: AppState, exam: Exam): Message {
        val date = ScheduleEngine.parseDate(exam.date)
        val range = date?.let { ScheduleEngine.lessonRange(state, it, exam.lessonId) }
        val whenText = range?.let { " · $it" }.orEmpty()
        return Message(
            title = "Zítra píšeš písemku",
            body = "${exam.title} · ${state.subjectName(exam.subjectId)} · " +
                "${date?.let(ScheduleEngine::formattedDateShort).orEmpty()}$whenText\nHodně štěstí!",
        )
    }

    fun examWeekend(state: AppState, exam: Exam): Message {
        val date = ScheduleEngine.parseDate(exam.date)
        val range = date?.let { ScheduleEngine.lessonRange(state, it, exam.lessonId) }
        val whenText = range?.let { " · $it" }.orEmpty()
        return Message(
            title = "Příští týden tě čeká písemka",
            body = "${exam.title} · ${state.subjectName(exam.subjectId)} · " +
                "${date?.let(ScheduleEngine::formattedDateShort).orEmpty()}$whenText\nHodně štěstí!",
        )
    }
}
