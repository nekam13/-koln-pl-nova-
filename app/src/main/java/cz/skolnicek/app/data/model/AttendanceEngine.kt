package cz.skolnicek.app.data.model

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import java.util.Locale

enum class AttendanceDayStatus(val label: String) {
    NO_SCHOOL("Bez výuky"),
    OK("Bez absence"),
    DEVIATION("Pozdní příchod / brzký odchod"),
    ABSENT("Absence"),
    PLANNED("Plánovaná absence"),
}

data class AttendanceOccurrence(
    val date: LocalDate,
    val lesson: ResolvedLesson,
)

data class AttendanceSummary(
    val totalLessons: Int = 0,
    val missed: Int = 0,
    val late: Int = 0,
    val early: Int = 0,
    val planned: Int = 0,
    val percent: Double = 0.0,
    val thresholdPercent: Int = 25,
    val records: List<AttendanceRecord> = emptyList(),
) {
    val overThreshold: Boolean get() = percent > thresholdPercent
    val hasData: Boolean get() = totalLessons > 0
}

data class AttendanceDay(
    val date: LocalDate,
    val status: AttendanceDayStatus,
    val lessons: Int = 0,
    val missed: Int = 0,
    val late: Int = 0,
    val early: Int = 0,
    val planned: Int = 0,
)

/**
 * Počítá absenci z reálného rozvrhu: respektuje volno, suplování, odpadlé
 * hodiny i mimořádné hodiny. Pozdní příchod a brzký odchod se evidují
 * odděleně a do procenta plné absence nevstupují.
 */
object AttendanceEngine {

    fun fullRangeFor(state: AppState, scope: AttendanceScope): Pair<LocalDate, LocalDate> =
        when (scope) {
            AttendanceScope.SEMESTER -> SchoolPeriods.semesterRange(state.settings)
            AttendanceScope.SCHOOL_YEAR -> SchoolPeriods.schoolYearRange(state.settings)
        }

    fun rangeFor(state: AppState, scope: AttendanceScope, today: LocalDate = LocalDate.now()): Pair<LocalDate, LocalDate> {
        val (start, end) = fullRangeFor(state, scope)
        return start to if (end.isBefore(today)) end else today
    }

    fun occurrences(
        state: AppState,
        subjectId: String?,
        from: LocalDate,
        to: LocalDate,
    ): List<AttendanceOccurrence> {
        if (to.isBefore(from)) return emptyList()
        val result = mutableListOf<AttendanceOccurrence>()
        var date = from
        while (!date.isAfter(to)) {
            ScheduleEngine.lessonsForDate(state, date)
                .filter { !it.dropped }
                .filter { subjectId == null || it.subjectId == subjectId }
                .forEach { result += AttendanceOccurrence(date, it) }
            date = date.plusDays(1)
        }
        return result
    }

    fun summary(
        state: AppState,
        subjectId: String?,
        scope: AttendanceScope = state.settings.attendance.scope,
        today: LocalDate = LocalDate.now(),
    ): AttendanceSummary {
        val (from, to) = rangeFor(state, scope, today)
        val occurrences = occurrences(state, subjectId, from, to)
        val records = state.currentAttendance.filter { record ->
            val date = ScheduleEngine.parseDate(record.date) ?: return@filter false
            !date.isBefore(from) && !date.isAfter(to) &&
                (subjectId == null || record.subjectId == subjectId)
        }
        val (fullStart, fullEnd) = fullRangeFor(state, scope)
        val planned = state.currentAttendance.count { record ->
            val date = ScheduleEngine.parseDate(record.date) ?: return@count false
            record.planned && date.isAfter(today) && !date.isBefore(fullStart) && !date.isAfter(fullEnd) &&
                (subjectId == null || record.subjectId == subjectId)
        }
        var missed = 0
        var late = 0
        var early = 0
        occurrences.forEach { occurrence ->
            val record = recordFor(records, occurrence.date, occurrence.lesson) ?: return@forEach
            if (record.planned && occurrence.date.isAfter(today)) return@forEach
            when (record.status) {
                AttendanceStatus.ABSENT -> missed++
                AttendanceStatus.LATE -> late++
                AttendanceStatus.EARLY -> early++
                AttendanceStatus.PRESENT -> Unit
            }
        }
        val percent = if (occurrences.isEmpty()) 0.0 else missed * 100.0 / occurrences.size
        return AttendanceSummary(
            totalLessons = occurrences.size,
            missed = missed,
            late = late,
            early = early,
            planned = planned,
            percent = percent,
            thresholdPercent = state.settings.attendance.thresholdPercent,
            records = records,
        )
    }

    fun lastDays(
        state: AppState,
        subjectId: String?,
        today: LocalDate = LocalDate.now(),
        days: Int = 30,
    ): List<AttendanceDay> {
        val start = today.minusDays((days - 1).toLong())
        val records = state.currentAttendance.filter { record ->
            val date = ScheduleEngine.parseDate(record.date) ?: return@filter false
            !date.isBefore(start) && !date.isAfter(today) &&
                (subjectId == null || record.subjectId == subjectId)
        }
        return (0 until days).map { offset ->
            val date = start.plusDays(offset.toLong())
            day(state, date, subjectId, records, today)
        }
    }

    fun day(
        state: AppState,
        date: LocalDate,
        subjectId: String? = null,
        records: List<AttendanceRecord> = state.currentAttendance,
        today: LocalDate = LocalDate.now(),
    ): AttendanceDay {
        val lessons = ScheduleEngine.lessonsForDate(state, date)
            .filter { !it.dropped }
            .filter { subjectId == null || it.subjectId == subjectId }
        if (lessons.isEmpty()) return AttendanceDay(date, AttendanceDayStatus.NO_SCHOOL)
        var missed = 0
        var late = 0
        var early = 0
        var planned = 0
        lessons.forEach { lesson ->
            val record = recordFor(records, date, lesson) ?: return@forEach
            if (record.planned && date.isAfter(today)) {
                planned++
                return@forEach
            }
            when (record.status) {
                AttendanceStatus.ABSENT -> missed++
                AttendanceStatus.LATE -> late++
                AttendanceStatus.EARLY -> early++
                AttendanceStatus.PRESENT -> Unit
            }
        }
        val status = when {
            planned > 0 -> AttendanceDayStatus.PLANNED
            missed > 0 -> AttendanceDayStatus.ABSENT
            late > 0 || early > 0 -> AttendanceDayStatus.DEVIATION
            else -> AttendanceDayStatus.OK
        }
        return AttendanceDay(date, status, lessons.size, missed, late, early, planned)
    }

    fun hasEnded(date: LocalDate, end: String, now: LocalDateTime = LocalDateTime.now()): Boolean {
        val today = now.toLocalDate()
        if (date.isBefore(today)) return true
        if (date.isAfter(today)) return false
        val endTime = ScheduleEngine.parseTime(end) ?: return false
        return !now.toLocalTime().isBefore(endTime)
    }

    fun recordFor(
        records: List<AttendanceRecord>,
        date: LocalDate,
        lesson: ResolvedLesson,
    ): AttendanceRecord? {
        val iso = date.toString()
        return records.firstOrNull {
            it.date == iso && it.subjectId == lesson.subjectId &&
                (it.lessonId == lesson.sourceId || it.lessonId == lesson.id)
        } ?: records.firstOrNull {
            it.date == iso && it.subjectId == lesson.subjectId && it.lessonId == null &&
                (it.slot == null || it.slot == lesson.slot)
        }
    }

    fun compactText(summary: AttendanceSummary): String {
        if (!summary.hasData) return "bez odučených hodin"
        val percent = String.format(Locale.forLanguageTag("cs-CZ"), "%.1f", summary.percent)
        return "${summary.missed} z ${summary.totalLessons} h · $percent %"
    }

    fun daysBetween(from: LocalDate, to: LocalDate): Long =
        ChronoUnit.DAYS.between(from, to).coerceAtLeast(0)
}
