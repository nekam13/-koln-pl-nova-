package cz.skolnicek.app

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class OrionMetadataTest {

    private fun rootFile(name: String): File {
        val direct = File(name)
        return if (direct.exists()) direct else File("../$name")
    }

    @Test
    fun catalogEntryMatchesTheApp() {
        val file = rootFile("orion-store.json")
        assertTrue("orion-store.json must exist", file.exists())
        val entry = Json.parseToJsonElement(file.readText()).jsonObject
        assertEquals("cz.skolnicek.app", entry.string("packageName"))
        assertEquals("skolnicek", entry.string("releaseKeyword"))
        assertEquals("nekam13/skolni-planovac-md3", entry.string("githubRepo"))
        assertEquals("Education", entry.string("category"))

        val screenshots = entry["screenshots"]!!.jsonArray
        assertTrue("at least four screenshots", screenshots.size >= 4)
        screenshots.forEach { url ->
            val name = url.jsonPrimitive.content.substringAfterLast('/')
            assertTrue("missing screenshot $name", rootFile("assets/screenshots/$name").exists())
        }
        assertTrue(rootFile("assets/icon-512.png").exists())
    }

    @Test
    fun releaseNotesMatchVersionAndAsset() {
        val notes = rootFile("RELEASE_NOTES_1.0.5.md").readText()
        assertTrue(notes.contains("skolnicek-1.0.5.apk"))
        assertTrue(notes.contains("cz.skolnicek.app"))
        assertTrue(notes.contains("v1.0.5"))
        assertTrue(notes.contains("Mimoškolní"))
        assertTrue(notes.contains("Celý den přítomen"))
        assertTrue(notes.contains("prázdnin"))
    }

    @Test
    fun buildFileUsesVersion105() {
        val build = rootFile("app/build.gradle.kts").readText()
        assertTrue(build.contains("versionCode = 6"))
        assertTrue(build.contains("versionName = \"1.0.5\""))
    }

    private fun JsonObject.string(key: String): String = this[key]!!.jsonPrimitive.content
}
