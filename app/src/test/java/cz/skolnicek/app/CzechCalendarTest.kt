package cz.skolnicek.app

import cz.skolnicek.app.data.model.CzechCalendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CzechCalendarTest {

    @Test
    fun `easter sunday matches known years`() {
        assertEquals(LocalDate.of(2025, 4, 20), CzechCalendar.easterSunday(2025))
        assertEquals(LocalDate.of(2026, 4, 5), CzechCalendar.easterSunday(2026))
        assertEquals(LocalDate.of(2027, 3, 28), CzechCalendar.easterSunday(2027))
    }

    @Test
    fun `public holidays cover fixed and moveable days`() {
        val holidays = CzechCalendar.publicHolidays(2027)
        assertTrue(holidays.any { it.name == "Den české státnosti" && it.from == "2027-09-28" })
        assertTrue(holidays.any { it.name == "Den vzniku samostatného československého státu" && it.from == "2027-10-28" })
        assertTrue(holidays.any { it.name == "Velký pátek" && it.from == "2027-03-26" })
        assertTrue(holidays.any { it.name == "Velikonoční pondělí" && it.from == "2027-03-29" })
    }

    @Test
    fun `spring break follows the turnus table for 2026`() {
        assertEquals(LocalDate.of(2026, 2, 2) to LocalDate.of(2026, 2, 8), CzechCalendar.springBreak(2026, 1))
        assertEquals(LocalDate.of(2026, 3, 2) to LocalDate.of(2026, 3, 8), CzechCalendar.springBreak(2026, 5))
        assertEquals(LocalDate.of(2026, 3, 9) to LocalDate.of(2026, 3, 15), CzechCalendar.springBreak(2026, 6))
    }

    @Test
    fun `spring break turnus rotates every year`() {
        assertEquals(listOf(6, 1, 2, 3, 4, 5), CzechCalendar.springOrder(2027))
        assertEquals(LocalDate.of(2027, 2, 1) to LocalDate.of(2027, 2, 7), CzechCalendar.springBreak(2027, 6))
        assertEquals(LocalDate.of(2027, 2, 22) to LocalDate.of(2027, 2, 28), CzechCalendar.springBreak(2027, 3))
    }

    @Test
    fun `school year holidays include region spring break and offline breaks`() {
        val holidays = CzechCalendar.holidaysForSchoolYear("2027-06-30", "JHM")
        assertTrue(holidays.any { it.name == "Podzimní prázdniny" && it.from == "2026-10-29" })
        assertTrue(holidays.any { it.name == "Vánoční prázdniny" && it.from == "2026-12-23" && it.to == "2027-01-02" })
        assertTrue(holidays.any { it.name == "Pololetní prázdniny" && it.from == "2027-01-29" })
        assertTrue(holidays.any { it.name == "Velikonoční prázdniny" && it.from == "2027-03-25" && it.to == "2027-03-26" })
        assertTrue(holidays.any { it.name.startsWith("Jarní prázdniny") && it.from == "2027-02-22" })
        assertTrue(holidays.any { it.name == "Letní prázdniny" && it.from == "2027-07-01" && it.to == "2027-08-31" })
        assertTrue(holidays.any { it.name == "Den české státnosti" && it.from == "2026-09-28" })
        assertTrue(holidays.all { it.source == CzechCalendar.SOURCE })
    }

    @Test
    fun `explicit turnus overrides the region default`() {
        val holidays = CzechCalendar.holidaysForSchoolYear("2027-06-30", "JHM", turnus = 5)
        val spring = holidays.first { it.name.startsWith("Jarní prázdniny") }
        assertEquals("2027-03-08", spring.from)
        assertTrue(spring.name.endsWith("turnus 5"))
    }

    @Test
    fun `all czech regions have unique ids and turnus`() {
        assertEquals(14, CzechCalendar.regions.size)
        assertEquals(14, CzechCalendar.regions.map { it.id }.toSet().size)
        CzechCalendar.regions.forEach { region ->
            assertTrue(region.turnus in 1..6)
            assertNotNull(CzechCalendar.regionLabel(region.id))
        }
    }
}
