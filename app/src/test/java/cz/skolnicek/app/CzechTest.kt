package cz.skolnicek.app

import cz.skolnicek.app.util.Czech
import org.junit.Assert.assertEquals
import org.junit.Test

class CzechTest {

    @Test
    fun `time ago uses correct day forms`() {
        val now = 1_800_000_000_000L
        assertEquals("před 1 dnem", Czech.timeAgo(now - 86_400_000L, now))
        assertEquals("před 2 dny", Czech.timeAgo(now - 2 * 86_400_000L, now))
        assertEquals("před 5 dny", Czech.timeAgo(now - 5 * 86_400_000L, now))
    }

    @Test
    fun `zero slot is labelled as extra lesson`() {
        assertEquals("H0 (nultá hodina)", Czech.slotLabel(0))
        assertEquals("H3", Czech.slotLabel(3))
    }
}
