package cz.skolnicek.app

import cz.skolnicek.app.data.model.DailyQuotes
import cz.skolnicek.app.data.model.Holiday
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DailyQuotesTest {

    @Test
    fun `quote pools have the promised sizes`() {
        assertEquals(10, DailyQuotes.quotesFor(1).size)
        assertEquals(10, DailyQuotes.quotesFor(7).size)
        assertEquals(20, DailyQuotes.holidayQuotes.size)
        assertEquals(5, DailyQuotes.stateHolidayQuotes.size)
    }

    @Test
    fun `same date returns the same quote on every screen`() {
        val date = LocalDate.of(2026, 12, 18)
        assertEquals(DailyQuotes.forDate(date), DailyQuotes.forDate(date))
    }

    @Test
    fun `state holidays use the dedicated five quotes`() {
        val october = Holiday("Den vzniku samostatného československého státu", "2026-10-28", "2026-10-28")
        val november = Holiday("Den boje za svobodu a demokracii", "2026-11-17", "2026-11-17")
        assertEquals(DailyQuotes.Kind.STATE, DailyQuotes.kindFor(LocalDate.of(2026, 10, 28), october))
        assertEquals(DailyQuotes.Kind.STATE, DailyQuotes.kindFor(LocalDate.of(2026, 11, 17), november))
        assertTrue(DailyQuotes.forDate(LocalDate.of(2026, 10, 28), october) in DailyQuotes.stateHolidayQuotes)
        assertTrue(DailyQuotes.forDate(LocalDate.of(2026, 11, 17), november) in DailyQuotes.stateHolidayQuotes)
    }

    @Test
    fun `ordinary school holidays use the holiday pool`() {
        val christmas = Holiday("Vánoční prázdniny", "2026-12-23", "2027-01-02")
        val date = LocalDate.of(2026, 12, 24)
        assertEquals(DailyQuotes.Kind.HOLIDAY, DailyQuotes.kindFor(date, christmas))
        assertTrue(DailyQuotes.forDate(date, christmas) in DailyQuotes.holidayQuotes)
    }

    @Test
    fun `quotes contain text and author without emoji`() {
        val all = (1..7).flatMap(DailyQuotes::quotesFor) +
            DailyQuotes.holidayQuotes +
            DailyQuotes.stateHolidayQuotes
        all.forEach { quote ->
            assertTrue(quote.text.isNotBlank())
            assertTrue(quote.author.isNotBlank())
            assertFalse(quote.text.any { it.code > 0x1F000 })
        }
    }
}
