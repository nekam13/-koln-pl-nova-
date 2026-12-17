package cz.skolnicek.app.ui

import cz.skolnicek.app.data.model.AppState
import cz.skolnicek.app.data.model.ScheduleEngine
import cz.skolnicek.app.util.Czech
import java.time.LocalDate
import java.time.LocalDateTime

/** Přirozená uvítací věta podle denní doby a skutečného obsahu dne. */
object ScheduleGreeting {

    fun message(state: AppState, date: LocalDate, now: LocalDateTime = LocalDateTime.now()): String {
        return if (date != now.toLocalDate()) overview(state, date) else todayMessage(state, now)
    }

    private fun todayMessage(state: AppState, now: LocalDateTime): String {
        val today = now.toLocalDate()
        val greeting = greeting(now.hour)
        if (now.hour >= 12) return tomorrowMessage(state, today.plusDays(1), greeting)

        val day = ScheduleEngine.scheduleForDate(state, today)
        day.holiday?.let { return "$greeting! Dnes je ${it.name}, tak si odpočiň." }
        val lessons = day.lessons.count { !it.dropped }
        if (lessons == 0) {
            return if (ScheduleEngine.isWeekend(today)) {
                "$greeting! Dnes je víkend, žádné hodiny."
            } else {
                "$greeting! Dnes nemáš žádné hodiny."
            }
        }
        val parts = mutableListOf("$lessons ${Czech.lessons(lessons)}")
        val exams = examsOn(state, today)
        val homework = homeworkOn(state, today)
        if (exams > 0) parts += "$exams ${Czech.exams(exams)}"
        if (homework > 0) parts += "$homework ${Czech.homework(homework)}"
        return "$greeting! Dnes tě čeká ${join(parts)}."
    }

    private fun tomorrowMessage(state: AppState, tomorrow: LocalDate, greeting: String): String {
        val day = ScheduleEngine.scheduleForDate(state, tomorrow)
        day.holiday?.let { return "$greeting! Zítra je ${it.name}, tak si odpočiň." }
        val lessons = day.lessons.count { !it.dropped }
        if (lessons == 0) {
            return if (ScheduleEngine.isWeekend(tomorrow)) {
                "$greeting! Zítra je víkend, žádné hodiny."
            } else {
                "$greeting! Zítra nemáš žádné hodiny."
            }
        }
        val parts = mutableListOf("$lessons ${Czech.lessons(lessons)}")
        val exams = examsOn(state, tomorrow)
        val homework = homeworkOn(state, tomorrow)
        if (exams > 0) parts += "$exams ${Czech.exams(exams)}"
        if (homework > 0) parts += "$homework ${Czech.homework(homework)}"
        return "$greeting! Zítra tě čeká ${join(parts)}."
    }

    private fun overview(state: AppState, date: LocalDate): String {
        val day = ScheduleEngine.scheduleForDate(state, date)
        val prefix = "Přehled na ${ScheduleEngine.accusativeDay(date.dayOfWeek.value)} " +
            ScheduleEngine.formattedDateDayMonth(date)
        day.holiday?.let { return "$prefix: ${it.name}, volno." }
        val lessons = day.lessons.count { !it.dropped }
        if (lessons == 0) {
            return if (ScheduleEngine.isWeekend(date)) "$prefix: víkend." else "$prefix: žádné hodiny."
        }
        val parts = mutableListOf("$lessons ${Czech.lessons(lessons)}")
        val exams = examsOn(state, date)
        val homework = homeworkOn(state, date)
        if (exams > 0) parts += "$exams ${Czech.exams(exams)}"
        if (homework > 0) parts += "$homework ${Czech.homework(homework)}"
        return "$prefix: ${join(parts)}."
    }

    private fun examsOn(state: AppState, date: LocalDate): Int =
        state.currentExams.count { it.date == date.toString() && it.gradeId == null }

    private fun homeworkOn(state: AppState, date: LocalDate): Int =
        state.currentHomework.count { it.date == date.toString() && !it.done }

    private fun greeting(hour: Int): String = when (hour) {
        in 5..8 -> "Dobré ráno"
        in 9..11 -> "Hezké dopoledne"
        in 12..17 -> "Hezké odpoledne"
        else -> "Hezký večer"
    }

    private fun join(parts: List<String>): String = when (parts.size) {
        1 -> parts[0]
        2 -> "${parts[0]} a ${parts[1]}"
        else -> "${parts.dropLast(1).joinToString(", ")} a ${parts.last()}"
    }
}
