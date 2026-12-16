package cz.skolnicek.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import cz.skolnicek.app.data.db.AppDatabase
import cz.skolnicek.app.data.model.DemoData
import cz.skolnicek.app.data.model.Grade
import cz.skolnicek.app.data.model.LessonChange
import cz.skolnicek.app.data.model.ScheduleEngine
import cz.skolnicek.app.data.model.Subject
import cz.skolnicek.app.data.repo.AppRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AppRepositoryTest {

    private lateinit var db: AppDatabase
    private lateinit var repository: AppRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = AppRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `first load seeds demo data and stores it in room`() = runBlocking {
        repository.load()
        assertTrue(repository.demoPresent.value)
        assertEquals(6, repository.state.value.subjects.size)
        assertEquals(24, repository.state.value.schedule.size)

        val second = AppRepository(db)
        second.load()
        assertEquals(6, second.state.value.subjects.size)
        assertTrue(second.demoPresent.value)
    }

    @Test
    fun `saving a subject persists it across repository instances`() = runBlocking {
        repository.load()
        val subject = Subject("bio", "Biologie", "BIO")
        repository.saveSubject(subject)

        val second = AppRepository(db)
        second.load()
        assertTrue(second.state.value.subjects.any { it.id == "bio" })
        assertEquals("Biologie", second.state.value.subjects.first { it.id == "bio" }.name)
    }

    @Test
    fun `deleting demo keeps user data`() = runBlocking {
        repository.load()
        repository.saveSubject(Subject("bio", "Biologie", "BIO"))
        repository.clearDemoData()

        val state = repository.state.value
        assertFalse(repository.demoPresent.value)
        assertEquals(listOf("bio"), state.subjects.map { it.id })
        assertTrue(state.schedule.isEmpty())
        assertTrue(state.grades.isEmpty())
        assertTrue(state.exams.isEmpty())
        assertTrue(state.exceptions.isEmpty())
        assertEquals(9, state.settings.bells.size)
    }

    @Test
    fun `reset all leaves an empty but usable state`() = runBlocking {
        repository.load()
        repository.resetAll()

        val state = repository.state.value
        assertTrue(state.isEmpty)
        assertFalse(repository.demoPresent.value)
        assertEquals(9, state.settings.bells.size)
        assertNotNull(ScheduleEngine.parseDate(state.settings.schoolYearEnd))
    }

    @Test
    fun `finishing an exam writes a grade and hides the exam from active`() = runBlocking {
        repository.load()
        val exam = repository.state.value.exams.single()
        val grade = Grade("grade-1", exam.subjectId, "1", 2, false, exam.date)
        repository.finishExam(exam.id, grade)

        val state = repository.state.value
        val storedExam = state.exams.first { it.id == exam.id }
        assertEquals("grade-1", storedExam.gradeId)
        assertTrue(state.grades.any { it.id == "grade-1" })
        assertEquals(5, state.grades.size)
    }

    @Test
    fun `deleting the grade reopens the exam`() = runBlocking {
        repository.load()
        val exam = repository.state.value.exams.single()
        repository.finishExam(exam.id, Grade("grade-1", exam.subjectId, "1", 1, false, exam.date))
        repository.deleteGrade("grade-1")
        assertNull(repository.state.value.exams.first { it.id == exam.id }.gradeId)
    }

    @Test
    fun `lesson change applies only to the selected date`() = runBlocking {
        repository.load()
        val date = LocalDate.of(2026, 3, 2)
        val target = repository.state.value.schedule.first { it.weekday == 1 }
        repository.saveLessonChange(
            date,
            LessonChange(sourceId = target.id, teacher = "Zástup", room = "301"),
            extra = false,
        )

        val changed = ScheduleEngine.scheduleForDate(repository.state.value, date).lessons
            .first { it.sourceId == target.id }
        assertEquals("Zástup", changed.teacher)
        assertTrue(changed.changed)

        val otherMonday = ScheduleEngine.scheduleForDate(
            repository.state.value,
            LocalDate.of(2026, 3, 9),
        ).lessons.first { it.sourceId == target.id }
        assertEquals(target.teacher, otherMonday.teacher)
        assertFalse(otherMonday.changed)
    }

    @Test
    fun `extra lesson can be added and deleted`() = runBlocking {
        repository.load()
        val date = LocalDate.of(2026, 3, 2)
        val change = LessonChange(
            id = "extra-1",
            extra = true,
            subjectId = "inf",
            slot = 7,
            start = "13:00",
            end = "13:45",
            room = "PC 2",
        )
        repository.saveLessonChange(date, change, extra = true)
        assertNotNull(ScheduleEngine.findLesson(repository.state.value, date, "extra-1"))

        repository.deleteExtraLesson(date, "extra-1")
        assertNull(ScheduleEngine.findLesson(repository.state.value, date, "extra-1"))
    }

    @Test
    fun `default schedule replaces the weekday`() = runBlocking {
        repository.load()
        val replacement = repository.state.value.schedule.first { it.weekday == 1 }
            .copy(id = "only-monday", subjectId = "mat", slot = 1, start = "08:00", end = "08:45")
        repository.saveDefaultDay(1, listOf(replacement))

        val mondayLessons = repository.state.value.schedule.filter { it.weekday == 1 }
        assertEquals(1, mondayLessons.size)
        assertEquals("only-monday", mondayLessons.single().id)
        assertEquals(20, repository.state.value.schedule.size)
    }

    @Test
    fun `import replaces the whole state`() = runBlocking {
        repository.load()
        repository.importState(DemoData.emptyState(LocalDate.of(2026, 3, 2)))
        assertTrue(repository.state.value.isEmpty)
        assertFalse(repository.demoPresent.value)

        repository.importState(DemoData.create(LocalDate.of(2026, 3, 2)))
        assertEquals(6, repository.state.value.subjects.size)
    }

    @Test
    fun `state revision and timestamp grow with every change`() = runBlocking {
        repository.load()
        val before = repository.state.value
        repository.saveSubject(Subject("bio", "Biologie", "BIO"))
        val after = repository.state.value
        assertEquals(before.revision + 1, after.revision)
        assertNotNull(after.updatedAt)
    }
}
