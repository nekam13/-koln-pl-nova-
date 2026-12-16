package cz.skolnicek.app

import cz.skolnicek.app.data.model.SubjectColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SubjectColorsTest {

    @Test
    fun `color is deterministic`() {
        assertEquals(SubjectColors.paletteFor("Matematika"), SubjectColors.paletteFor("Matematika"))
        assertEquals(SubjectColors.hueFor("Český jazyk"), SubjectColors.hueFor("Český jazyk"))
    }

    @Test
    fun `different subjects get different hues`() {
        assertNotEquals(SubjectColors.hueFor("Matematika"), SubjectColors.hueFor("Dějepis"))
        assertNotEquals(SubjectColors.hueFor("Fyzika"), SubjectColors.hueFor("Informatika"))
    }

    @Test
    fun `hue is always in range`() {
        listOf("Matematika", "Český jazyk", "Anglický jazyk", "Informatika", "Dějepis", "Fyzika", "Hudební výchova", "Tělesná výchova")
            .forEach { name -> assertTrue(SubjectColors.hueFor(name) in 0..359) }
    }

    @Test
    fun `palette colors are opaque argb`() {
        val palette = SubjectColors.paletteFor("Fyzika")
        listOf(
            palette.lightContainer,
            palette.lightContent,
            palette.darkContainer,
            palette.darkContent,
            palette.lightAccent,
            palette.darkAccent,
        ).forEach { color -> assertEquals(0xFF, (color shr 24) and 0xFF) }
    }

    @Test
    fun `hsl produces valid channels`() {
        val white = SubjectColors.hsl(0, 0.0, 1.0)
        assertEquals(0xFFFFFFFF.toInt(), white)
        val black = SubjectColors.hsl(200, 0.5, 0.0)
        assertEquals(0xFF000000.toInt(), black)
    }
}
