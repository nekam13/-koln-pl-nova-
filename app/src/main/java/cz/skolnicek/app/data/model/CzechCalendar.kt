package cz.skolnicek.app.data.model

import java.time.DayOfWeek
import java.time.LocalDate

/**
 * Offline kalendář českých státních svátků a školních prázdnin.
 *
 * Termíny jarních prázdnin vycházejí z turnusů stanovených vyhláškou
 * č. 217/2019 Sb. pro roky 2022–2028. Turnusy se každý rok posouvají,
 * takže se data počítají pro zvolený školní rok a kraj. Vše se ukládá
 * do Room databáze a uživatel může každý záznam ručně upravit.
 */
object CzechCalendar {

    const val SOURCE = "calendar"

    data class Region(
        val id: String,
        val label: String,
        val turnus: Int,
    )

    /**
     * Kraj a turnus jarních prázdnin podle okresu krajského města.
     * Turnus je pořadí týdne v roce 2026; v dalších letech se posouvá.
     * Středočeský kraj je rozdělený do pěti turnusů, proto se používá
     * turnus Kladna, které je reprezentativní pro většinu okresů.
     */
    val regions: List<Region> = listOf(
        Region("PHA", "Praha", 3),
        Region("STC", "Středočeský kraj", 6),
        Region("JHC", "Jihočeský kraj", 2),
        Region("PLK", "Plzeňský kraj", 5),
        Region("KVK", "Karlovarský kraj", 4),
        Region("ULK", "Ústecký kraj", 1),
        Region("LBK", "Liberecký kraj", 6),
        Region("HKK", "Královéhradecký kraj", 5),
        Region("PAK", "Pardubický kraj", 2),
        Region("VYS", "Kraj Vysočina", 6),
        Region("JHM", "Jihomoravský kraj", 3),
        Region("OLK", "Olomoucký kraj", 1),
        Region("ZLK", "Zlínský kraj", 5),
        Region("MSK", "Moravskoslezský kraj", 2),
    )

    /** Pořadí turnusů v roce 2026; každý další rok se posune o týden. */
    private val baseOrder2026 = listOf(1, 2, 3, 4, 5, 6)

    fun region(id: String?): Region? = regions.firstOrNull { it.id == id }

    fun regionLabel(id: String?): String? = region(id)?.label

    fun defaultTurnus(id: String?): Int = region(id)?.turnus ?: 1

    fun validTurnus(turnus: Int?): Int? = turnus?.takeIf { it in 1..6 }

    /** Pořadí turnusů po týdnech; každý rok se cyklicky posune. */
    fun springOrder(year: Int): List<Int> {
        val delta = year - 2026
        return (0..5).map { index -> baseOrder2026[Math.floorMod(index - delta, 6)] }
    }

    fun springBreak(year: Int, turnus: Int): Pair<LocalDate, LocalDate> {
        var firstMonday = LocalDate.of(year, 2, 1)
        while (firstMonday.dayOfWeek != DayOfWeek.MONDAY) firstMonday = firstMonday.plusDays(1)
        val week = springOrder(year).indexOf(turnus).coerceAtLeast(0)
        val start = firstMonday.plusWeeks(week.toLong())
        return start to start.plusDays(6)
    }

    fun easterSunday(year: Int): LocalDate {
        val a = year % 19
        val b = year / 100
        val c = year % 100
        val d = b / 4
        val e = b % 4
        val f = (b + 8) / 25
        val g = (b - f + 1) / 3
        val h = (19 * a + b - d - g + 15) % 30
        val i = c / 4
        val k = c % 4
        val l = (32 + 2 * e + 2 * i - h - k) % 7
        val m = (a + 11 * h + 22 * l) / 451
        val month = (h + l - 7 * m + 114) / 31
        val day = ((h + l - 7 * m + 114) % 31) + 1
        return LocalDate.of(year, month, day)
    }

    /** Státní svátky a ostatní dny pracovního klidu v daném kalendářním roce. */
    fun publicHolidays(year: Int): List<Holiday> {
        val easter = easterSunday(year)
        return listOf(
            holiday("Den obnovy samostatného českého státu", LocalDate.of(year, 1, 1)),
            holiday("Velký pátek", easter.minusDays(2)),
            holiday("Velikonoční pondělí", easter.plusDays(1)),
            holiday("Svátek práce", LocalDate.of(year, 5, 1)),
            holiday("Den vítězství", LocalDate.of(year, 5, 8)),
            holiday("Den slovanských věrozvěstů Cyrila a Metoděje", LocalDate.of(year, 7, 5)),
            holiday("Den upálení mistra Jana Husa", LocalDate.of(year, 7, 6)),
            holiday("Den české státnosti", LocalDate.of(year, 9, 28)),
            holiday("Den vzniku samostatného československého státu", LocalDate.of(year, 10, 28)),
            holiday("Den boje za svobodu a demokracii", LocalDate.of(year, 11, 17)),
            holiday("Štědrý den", LocalDate.of(year, 12, 24)),
            holiday("1. svátek vánoční", LocalDate.of(year, 12, 25)),
            holiday("2. svátek vánoční", LocalDate.of(year, 12, 26)),
        )
    }

    fun schoolBreaks(schoolYearEnd: Int, regionId: String?, turnus: Int? = null): List<Holiday> {
        val startYear = schoolYearEnd - 1
        val easter = easterSunday(schoolYearEnd)
        val result = mutableListOf(
            Holiday("Podzimní prázdniny", "$startYear-10-29", "$startYear-10-30", SOURCE),
            Holiday("Vánoční prázdniny", "$startYear-12-23", "$schoolYearEnd-01-02", SOURCE),
            Holiday("Pololetní prázdniny", halfYearBreak(schoolYearEnd), halfYearBreak(schoolYearEnd), SOURCE),
            Holiday("Velikonoční prázdniny", easter.minusDays(3).toString(), easter.minusDays(2).toString(), SOURCE),
            Holiday("Letní prázdniny", "$schoolYearEnd-07-01", "$schoolYearEnd-08-31", SOURCE),
        )
        region(regionId)?.let { selected ->
            val selectedTurnus = validTurnus(turnus) ?: selected.turnus
            val (from, to) = springBreak(schoolYearEnd, selectedTurnus)
            result += Holiday(
                "Jarní prázdniny · ${selected.label} · turnus $selectedTurnus",
                from.toString(),
                to.toString(),
                SOURCE,
            )
        }
        return result
    }

    /**
     * Všechny svátky a prázdniny, které se týkají školního roku končícího
     * [schoolYearEnd] (od 1. 9. do 31. 8. následujícího roku).
     */
    fun holidaysForSchoolYear(
        schoolYearEnd: String,
        regionId: String?,
        turnus: Int? = null,
    ): List<Holiday> {
        val end = runCatching { LocalDate.parse(schoolYearEnd) }.getOrNull() ?: return emptyList()
        val endYear = end.year
        val startYear = endYear - 1
        val from = LocalDate.of(startYear, 9, 1)
        val to = LocalDate.of(endYear, 8, 31)
        return (publicHolidays(startYear) + publicHolidays(endYear) + schoolBreaks(endYear, regionId, turnus))
            .filter { holiday ->
                val start = runCatching { LocalDate.parse(holiday.from) }.getOrNull() ?: return@filter false
                val finish = runCatching { LocalDate.parse(holiday.to) }.getOrNull() ?: return@filter false
                !finish.isBefore(from) && !start.isAfter(to)
            }
            .distinctBy { "${it.name}|${it.from}|${it.to}" }
            .sortedWith(compareBy({ it.from }, { it.to }, { it.name }))
    }

    private fun halfYearBreak(year: Int): String {
        var date = LocalDate.of(year, 1, 29)
        while (date.dayOfWeek != DayOfWeek.FRIDAY) date = date.plusDays(1)
        return date.toString()
    }

    private fun holiday(name: String, date: LocalDate): Holiday =
        Holiday(name, date.toString(), date.toString(), SOURCE)
}
