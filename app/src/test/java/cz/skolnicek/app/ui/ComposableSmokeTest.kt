package cz.skolnicek.app.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import cz.skolnicek.app.data.model.Exam
import cz.skolnicek.app.data.model.Homework
import cz.skolnicek.app.data.model.LessonGroup
import cz.skolnicek.app.data.model.ResolvedLesson
import cz.skolnicek.app.data.model.Subject
import cz.skolnicek.app.data.prefs.AccentChoice
import cz.skolnicek.app.data.prefs.ThemeMode
import cz.skolnicek.app.ui.components.CalendarStrip
import cz.skolnicek.app.ui.components.DragDropState
import cz.skolnicek.app.ui.components.EmptyState
import cz.skolnicek.app.ui.components.ExamCard
import cz.skolnicek.app.ui.components.LessonCard
import cz.skolnicek.app.ui.theme.SkolnicekTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
class ComposableSmokeTest {

    @get:Rule
    val compose = createComposeRule()

    private val subject = Subject("mat", "Matematika", "M")

    @Test
    fun lessonCardShowsSubjectTeacherAndDoubleLesson() {
        val lesson = ResolvedLesson("a", "a", "mat", 1, "Nováková", "204", "08:00", "08:45")
        val group = LessonGroup(lesson, "09:40", true, listOf("a", "b"), 2)
        compose.setContent {
            SkolnicekTheme(ThemeMode.LIGHT, AccentChoice.TEAL, false) {
                val drag = remember { DragDropState() }
                LessonCard(group, subject, emptyList(), drag) {}
            }
        }
        compose.onNodeWithText("Matematika").assertIsDisplayed()
        compose.onNodeWithText("Nováková · H1–H2").assertIsDisplayed()
        compose.onNodeWithText("dvojhodinovka").assertIsDisplayed()
    }

    @Test
    fun lessonCardShowsHomework() {
        val lesson = ResolvedLesson("a", "a", "mat", 1, "Nováková", "204", "08:00", "08:45")
        val group = LessonGroup(lesson, "08:45", false, listOf("a"), 1)
        val homework = Homework("h", "Pracovní list", "", "mat", "2026-03-02")
        compose.setContent {
            SkolnicekTheme(ThemeMode.LIGHT, AccentChoice.TEAL, false) {
                val drag = remember { DragDropState() }
                LessonCard(group, subject, emptyList(), drag, homework = listOf(homework)) {}
            }
        }
        compose.onNodeWithText("DÚ: Pracovní list").assertIsDisplayed()
    }
    @Test
    fun examCardShowsSubjectAndDate() {
        val exam = Exam("e", "Čtvrtletní práce", "Kapitola 4", "mat", "2026-03-04")
        compose.setContent {
            SkolnicekTheme(ThemeMode.DARK, AccentChoice.BLUE, false) {
                ExamCard(exam, subject, null, null)
            }
        }
        compose.onNodeWithText("Čtvrtletní práce").assertIsDisplayed()
        compose.onNodeWithText("Matematika · 4. března 2026").assertIsDisplayed()
    }

    @Test
    fun calendarShowsWeekAndTodayButton() {
        val monday = LocalDate.of(2026, 3, 2)
        compose.setContent {
            SkolnicekTheme(ThemeMode.LIGHT, AccentChoice.DYNAMIC, false) {
                val drag = remember { DragDropState() }
                CalendarStrip(
                    weekStart = monday,
                    selectedDate = monday,
                    dragState = drag,
                    onSelectDate = {},
                    onPreviousWeek = {},
                    onNextWeek = {},
                    onToday = {},
                )
            }
        }
        compose.onNodeWithText("Dnes").assertIsDisplayed()
        compose.onNodeWithText("Po").assertIsDisplayed()
        compose.onNodeWithText("Ne").assertIsDisplayed()
        compose.onNodeWithText("březen 2026").assertIsDisplayed()
    }

    @Test
    fun emptyStateShowsAction() {
        compose.setContent {
            SkolnicekTheme(ThemeMode.SYSTEM, AccentChoice.GREEN, false) {
                EmptyState(
                    icon = Icons.Rounded.Add,
                    title = "Žádné hodiny",
                    text = "Přidej si hodinu.",
                    actionLabel = "Přidat",
                    onAction = {},
                )
            }
        }
        compose.onNodeWithText("Žádné hodiny").assertIsDisplayed()
        compose.onNodeWithText("Přidat").assertIsDisplayed()
    }
}
