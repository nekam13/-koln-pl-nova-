package cz.skolnicek.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.test.ext.junit.runners.AndroidJUnit4
import cz.skolnicek.app.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-420dpi")
class ScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun waitForText(text: String) {
        compose.waitUntil(timeoutMillis = 15_000) {
            compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun capture(name: String) {
        compose.waitForIdle()
        val view = compose.activity.window.decorView
        val width = view.width.takeIf { it > 0 } ?: 1080
        val height = view.height.takeIf { it > 0 } ?: 2340
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { view.draw(Canvas(bitmap)) }
        val dir = File("build/screenshots").apply { mkdirs() }
        FileOutputStream(File(dir, "$name.png")).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }

    @Test
    fun captureStoreScreenshots() {
        compose.waitUntil(timeoutMillis = 15_000) {
            compose.onAllNodesWithText("Přeskočit").fetchSemanticsNodes().isNotEmpty() ||
                compose.onAllNodesWithText("Tvůj rozvrh").fetchSemanticsNodes().isNotEmpty()
        }
        if (compose.onAllNodesWithText("Přeskočit").fetchSemanticsNodes().isNotEmpty()) {
            capture("05-uvitani")
            compose.onNodeWithText("Přeskočit").performClick()
        }
        waitForText("Tvůj rozvrh")
        capture("01-rozvrh")

        compose.onNodeWithText("Písemky").performClick()
        waitForText("Čeká tě")
        capture("02-pisemky")
        compose.onNodeWithTag("expandable-fab-toggle").performSemanticsAction(SemanticsActions.OnClick)
        compose.mainClock.advanceTimeBy(600)
        capture("07-fab-menu")
        compose.onNodeWithTag("expandable-fab-toggle").performSemanticsAction(SemanticsActions.OnClick)

        compose.onNodeWithText("Předměty").performClick()
        waitForText("Celkový vážený průměr")
        capture("03-predmety")
        compose.onNodeWithTag("expandable-fab-toggle").performSemanticsAction(SemanticsActions.OnClick)
        compose.mainClock.advanceTimeBy(600)
        capture("08-fab-menu-predmety")
        compose.onNodeWithTag("expandable-fab-toggle").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag("subjects-list").performScrollToNode(hasText("Matematika"))
        compose.onAllNodesWithText("Matematika").onFirst().performClick()
        waitForText("Předvídač známek")
        capture("06-predmet")

        compose.onNodeWithText("Nastavení").performClick()
        waitForText("Synchronizace zařízení")
        capture("04-nastaveni")

    }
}
