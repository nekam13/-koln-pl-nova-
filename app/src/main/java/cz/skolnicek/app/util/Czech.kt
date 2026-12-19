package cz.skolnicek.app.util

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

object Czech {

    val locale: Locale = Locale.forLanguageTag("cs-CZ")

    fun plural(count: Int, one: String, few: String, many: String): String = when {
        count == 1 -> one
        count in 2..4 -> few
        else -> many
    }

    fun lessons(count: Int): String = plural(count, "hodina", "hodiny", "hodin")
    fun subjects(count: Int): String = plural(count, "předmět", "předměty", "předmětů")
    fun grades(count: Int): String = plural(count, "známka", "známky", "známek")
    fun exams(count: Int): String = plural(count, "písemka", "písemky", "písemek")
    fun homework(count: Int): String = plural(count, "domácí úkol", "domácí úkoly", "domácích úkolů")
    fun days(count: Int): String = plural(count, "den", "dny", "dní")
    fun activities(count: Int): String = plural(count, "aktivita", "aktivity", "aktivit")
    fun records(count: Int): String = plural(count, "záznam", "záznamy", "záznamů")

    fun timeAgo(timestamp: Long, now: Long = System.currentTimeMillis()): String {
        if (timestamp <= 0L) return "zatím nikdy"
        val diff = (now - timestamp) / 1000
        return when {
            diff < 60 -> "právě teď"
            diff < 3600 -> "před ${diff / 60} min"
            diff < 86_400 -> "před ${diff / 3600} h"
            else -> {
                val days = diff / 86_400
                if (days == 1L) "před 1 dnem" else "před $days dny"
            }
        }
    }

    fun slotLabel(slot: Int): String = if (slot == 0) "H0 (nultá hodina)" else "H$slot"

    fun today(): String = LocalDate.now().format(DateTimeFormatter.ofPattern("d. MMMM yyyy", locale))

    fun clock(epochMillis: Long): String {
        val date = java.time.Instant.ofEpochMilli(epochMillis)
            .atZone(java.time.ZoneId.systemDefault())
            .toLocalDateTime()
        return date.format(DateTimeFormatter.ofPattern("d. M. yyyy HH:mm", locale))
    }

    fun decimal(value: Double): String = String.format(locale, "%.2f", value)
}
