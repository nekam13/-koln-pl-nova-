package cz.skolnicek.app

import cz.skolnicek.app.data.model.DemoData
import cz.skolnicek.app.data.model.SuggestionEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SuggestionEngineTest {

    private val state = DemoData.create(LocalDate.of(2026, 3, 2))

    @Test
    fun `teacher suggestions prefer the selected subject`() {
        val suggestions = SuggestionEngine.teachers(state, "mat")
        assertTrue(suggestions.preferred.isNotEmpty())
        assertEquals("Nováková", suggestions.preferred.first())
    }

    @Test
    fun `room suggestions include substitution rooms`() {
        val suggestions = SuggestionEngine.rooms(state, "inf")
        assertTrue(suggestions.preferred.contains("Laboratoř"))
        assertTrue(suggestions.preferred.contains("PC 2"))
    }

    @Test
    fun `unknown subject still offers all known values`() {
        val suggestions = SuggestionEngine.teachers(state, "neexistuje")
        assertTrue(suggestions.preferred.isEmpty())
        assertTrue(suggestions.others.isNotEmpty())
    }
}
