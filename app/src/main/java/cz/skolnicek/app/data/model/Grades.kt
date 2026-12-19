package cz.skolnicek.app.data.model

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

object Grades {

    val values: List<String> = listOf("1", "1-", "2", "2-", "3", "3-", "4", "4-", "5")

    /** Mínus znamená půl stupně navíc: 1- = 1,5. */
    fun gradeNumber(value: String): Double {
        val base = value.substringBefore('-').toIntOrNull() ?: return 0.0
        return base + if (value.endsWith("-")) 0.5 else 0.0
    }

    fun weightedAverage(grades: List<Grade>): Double? {
        val counted = grades.filterNot { it.star }
        if (counted.isEmpty()) return null
        val weight = counted.sumOf { it.weight }
        if (weight <= 0) return null
        val total = counted.sumOf { gradeNumber(it.value) * it.weight }
        return (total / weight * 100.0).roundToInt() / 100.0
    }

    fun formatAverage(value: Double?): String =
        value?.let { Formatters.decimal(it, 2) } ?: "—"

    fun label(value: String): String = if (value.endsWith("-")) "$value (${gradeNumber(value)})" else value

    /** Průměr ze dvojic hodnota/váha. Používá se i pro simulaci „co kdyby“. */
    fun averageOf(entries: List<Pair<String, Int>>): Double? {
        if (entries.isEmpty()) return null
        val weight = entries.sumOf { it.second }
        if (weight <= 0) return null
        val total = entries.sumOf { gradeNumber(it.first) * it.second }
        return (total / weight * 100.0).roundToInt() / 100.0
    }

    fun simulatedAverage(real: List<Grade>, simulated: List<SimulatedGrade>): Double? =
        averageOf(real.filterNot { it.star }.map { it.value to it.weight } + simulated.map { it.value to it.weight })

    fun reportValues(): List<String> = values

    fun gradeWord(count: Int): String = when (count) {
        1 -> "známka"
        in 2..4 -> "známky"
        else -> "známek"
    }
}


data class SimulatedGrade(
    val value: String,
    val weight: Int,
)

enum class TrendPeriod(val label: String) {
    WEEK("Týden"),
    MONTH("Měsíc"),
    SEMESTER("Pololetí"),
}

data class TrendBucket(
    val label: String,
    val average: Double?,
    val count: Int,
)

object GradeAnalytics {

    fun trend(
        grades: List<Grade>,
        period: TrendPeriod,
        today: LocalDate = LocalDate.now(),
        subjectId: String? = null,
    ): List<TrendBucket> {
        val filtered = grades.filter { subjectId == null || it.subjectId == subjectId }
        val dated = filtered.mapNotNull { grade ->
            val date = runCatching { LocalDate.parse(grade.date) }.getOrNull()
            if (date == null) null else date to grade
        }
        return when (period) {
            TrendPeriod.WEEK -> weekly(dated, today)
            TrendPeriod.MONTH, TrendPeriod.SEMESTER -> monthly(dated, today)
        }
    }

    private fun weekly(grades: List<Pair<LocalDate, Grade>>, today: LocalDate): List<TrendBucket> {
        val thisMonday = today.minusDays((today.dayOfWeek.value - 1).toLong())
        return (7 downTo 0).map { back ->
            val start = thisMonday.minusWeeks(back.toLong())
            val end = start.plusDays(6)
            val inWeek = grades.filter { !it.first.isBefore(start) && !it.first.isAfter(end) }.map { it.second }
            TrendBucket(
                label = start.format(DateTimeFormatter.ofPattern("d. M.", ScheduleEngine.czechLocale)),
                average = Grades.weightedAverage(inWeek),
                count = inWeek.size,
            )
        }
    }

    private fun monthly(grades: List<Pair<LocalDate, Grade>>, today: LocalDate): List<TrendBucket> {
        val current = YearMonth.from(today)
        return (5 downTo 0).map { back ->
            val month = current.minusMonths(back.toLong())
            val inMonth = grades.filter { YearMonth.from(it.first) == month }.map { it.second }
            TrendBucket(
                label = month.format(DateTimeFormatter.ofPattern("LLL", ScheduleEngine.czechLocale)),
                average = Grades.weightedAverage(inMonth),
                count = inMonth.size,
            )
        }
    }
}
