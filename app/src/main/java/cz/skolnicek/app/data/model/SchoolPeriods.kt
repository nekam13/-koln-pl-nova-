package cz.skolnicek.app.data.model

import java.time.LocalDate

/** Výpočty školního roku a pololetí. Všechna data jsou uložená jako ISO datum. */
object SchoolPeriods {

    private val yearPattern = Regex("^\\d{4}/\\d{4}$")

    fun normalize(settings: AppSettings, today: LocalDate = LocalDate.now()): AppSettings {
        val end = settings.schoolYearEnd.takeIf(::isDate) ?: schoolYearEnd(today)
        val year = settings.schoolYear.takeIf { yearPattern.matches(it) } ?: schoolYearFor(end)
        val breakDate = settings.semesterBreak.takeIf(::isDate) ?: semesterBreakFor(end)
        return settings.copy(
            schoolYearEnd = end,
            schoolYear = year,
            semester = settings.semester.coerceIn(1, 2),
            semesterBreak = breakDate,
        )
    }

    fun periodId(settings: AppSettings): String {
        val normalized = normalize(settings)
        return periodId(normalized.schoolYear, normalized.semester)
    }

    fun periodId(schoolYear: String, semester: Int): String =
        "$schoolYear-${semester.coerceIn(1, 2)}"

    fun label(settings: AppSettings): String {
        val normalized = normalize(settings)
        return "${normalized.schoolYear} · ${normalized.semester}. pololetí"
    }

    fun semesterLabel(semester: Int): String = "${semester.coerceIn(1, 2)}. pololetí"

    fun periodLabel(periodId: String): String {
        val separator = periodId.lastIndexOf('-')
        if (separator <= 0) return periodId
        val year = periodId.substring(0, separator)
        val semester = periodId.substring(separator + 1).toIntOrNull() ?: return periodId
        return "$year · ${semester}. pololetí"
    }

    fun schoolYearFor(end: String): String {
        val date = parse(end) ?: LocalDate.now()
        return "${date.year - 1}/${date.year}"
    }

    fun semesterFor(end: String, today: LocalDate = LocalDate.now()): Int {
        val breakDate = parse(semesterBreakFor(end)) ?: return 1
        return if (today.isAfter(breakDate)) 2 else 1
    }

    fun semesterBreakFor(end: String): String {
        val date = parse(end) ?: LocalDate.now()
        return LocalDate.of(date.year, 1, 31).toString()
    }

    fun nextSchoolYearEnd(end: String): String {
        val date = parse(end) ?: LocalDate.now()
        return date.plusYears(1).toString()
    }

    fun schoolYearEnd(today: LocalDate): String {
        val year = today.year + if (today.monthValue >= 7) 1 else 0
        return LocalDate.of(year, 6, 30).toString()
    }

    /** Rozsah školního roku: 1. 9. až konec roku. */
    fun schoolYearRange(settings: AppSettings): Pair<LocalDate, LocalDate> {
        val normalized = normalize(settings)
        val end = parse(normalized.schoolYearEnd) ?: LocalDate.now()
        return LocalDate.of(end.year - 1, 9, 1) to end
    }

    /** Rozsah aktuálního pololetí. */
    fun semesterRange(settings: AppSettings): Pair<LocalDate, LocalDate> {
        val normalized = normalize(settings)
        val range = schoolYearRange(normalized)
        val start = range.first
        val end = range.second
        val breakDate = parse(normalized.semesterBreak)
            ?: parse(semesterBreakFor(normalized.schoolYearEnd))
            ?: LocalDate.now()
        return if (normalized.semester == 1) {
            start to if (breakDate.isBefore(end)) breakDate else end
        } else {
            val secondStart = breakDate.plusDays(1)
            (if (secondStart.isAfter(start)) secondStart else start) to end
        }
    }

    fun isDate(value: String): Boolean = parse(value) != null

    private fun parse(value: String): LocalDate? = try {
        LocalDate.parse(value)
    } catch (_: Exception) {
        null
    }
}
