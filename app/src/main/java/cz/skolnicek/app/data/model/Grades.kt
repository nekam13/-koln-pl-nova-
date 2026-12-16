package cz.skolnicek.app.data.model

import java.util.Locale
import kotlin.math.roundToInt

object Grades {

    val values: List<String> = listOf("1", "1-", "2", "2-", "3", "3-", "4", "4-", "5")

    /** Mínus znamená půl stupně navíc: 1- = 1,5. */
    fun gradeNumber(value: String): Double {
        val base = value.substringBefore('-').toIntOrNull() ?: return 0.0
        return base + if (value.endsWith("-")) 0.5 else 0.0
    }

    fun weightedAverage(grades: List<Grade>): Double? {
        if (grades.isEmpty()) return null
        val weight = grades.sumOf { it.weight }
        if (weight <= 0) return null
        val total = grades.sumOf { gradeNumber(it.value) * it.weight }
        return (total / weight * 100.0).roundToInt() / 100.0
    }

    fun formatAverage(value: Double?): String =
        value?.let { String.format(Locale.forLanguageTag("cs-CZ"), "%.2f", it) } ?: "—"

    fun label(value: String): String = if (value.endsWith("-")) "$value (${gradeNumber(value)})" else value

    fun gradeWord(count: Int): String = when (count) {
        1 -> "známka"
        in 2..4 -> "známky"
        else -> "známek"
    }
}
