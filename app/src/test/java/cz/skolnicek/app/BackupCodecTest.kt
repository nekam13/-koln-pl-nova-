package cz.skolnicek.app

import cz.skolnicek.app.data.model.Activity
import cz.skolnicek.app.data.model.ActivityIcon
import cz.skolnicek.app.data.model.BackupCodec
import cz.skolnicek.app.data.model.BackupValidation
import cz.skolnicek.app.data.model.DayException
import cz.skolnicek.app.data.model.DemoData
import cz.skolnicek.app.data.model.Grade
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BackupCodecTest {

    private val webJson = """
        {
          "version": 1,
          "subjects": [{"id":"mat","name":"Matematika","abbr":"M"}],
          "schedule": [{"id":"d-1-0","weekday":1,"slot":1,"subjectId":"mat","teacher":"Nováková","room":"204","start":"08:00","end":"08:45"}],
          "exceptions": [],
          "holidays": [{"name":"Jarní prázdniny","from":"2026-03-02","to":"2026-03-05"}],
          "grades": [{"id":"g1","subjectId":"mat","value":"2-","weight":3,"star":true,"date":"2026-03-02"}],
          "exams": [{"id":"e1","title":"Písemka","description":"Kapitola 4","subjectId":"mat","date":"2026-03-02","lessonId":"d-1-0"}],
          "settings": {
            "schoolYearEnd": "2026-06-30",
            "bells": [{"slot":0,"start":"07:00","end":"07:45"}],
            "notifications": {"enabled": false, "lessonLead": 5, "testReminderHour": 18}
          }
        }
    """.trimIndent()

    @Test
    fun `imports json from the web prototype`() {
        val result = BackupCodec.validate(webJson)
        assertTrue(result is BackupValidation.Valid)
        val state = (result as BackupValidation.Valid).state
        assertEquals(1, state.subjects.size)
        assertEquals("Matematika", state.subjects.single().name)
        assertEquals(1, state.grades.size)
        assertEquals("2-", state.grades.single().value)
        assertEquals(1, state.exams.size)
        assertEquals("d-1-0", state.exams.single().lessonId)
    }

    @Test
    fun `legacy backup without homework loads an empty list`() {
        val result = BackupCodec.validate(webJson)
        assertTrue(result is BackupValidation.Valid)
        assertTrue((result as BackupValidation.Valid).state.homework.isEmpty())
    }

    @Test
    fun `round trip keeps all data`() {
        val original = DemoData.create(LocalDate.of(2026, 3, 2))
        val decoded = BackupCodec.decode(BackupCodec.encode(original))
        assertEquals(original, decoded)
    }

    @Test
    fun `encoded backup contains version and readable fields`() {
        val text = BackupCodec.encode(DemoData.create(LocalDate.of(2026, 3, 2)))
        assertTrue(text.contains("\"version\": 1"))
        assertTrue(text.contains("\"subjects\""))
        assertTrue(text.contains("Matematika"))
    }

    @Test
    fun `demo state passes validation`() {
        val state = DemoData.create(LocalDate.of(2026, 3, 2))
        assertTrue(BackupCodec.validateState(state).isEmpty())
    }

    @Test
    fun `rejects broken json`() {
        assertTrue(BackupCodec.validate("tohle není json") is BackupValidation.Invalid)
        assertTrue(BackupCodec.validate("{}") is BackupValidation.Invalid)
    }

    @Test
    fun `rejects invalid values`() {
        val state = DemoData.create(LocalDate.of(2026, 3, 2))
        val badWeight = state.copy(
            grades = state.grades + Grade("x", "mat", "1", 0, false, "2026-03-02"),
        )
        assertTrue(BackupCodec.validateState(badWeight).isNotEmpty())

        val badExamDate = state.copy(
            exams = state.exams.map { it.copy(date = "2026-99-99") },
        )
        assertTrue(BackupCodec.validateState(badExamDate).isNotEmpty())

        val badSlot = state.copy(
            schedule = state.schedule.map { it.copy(slot = 10) },
        )
        assertTrue(BackupCodec.validateState(badSlot).isNotEmpty())

        val badSubject = state.copy(
            grades = state.grades + Grade("y", "neexistuje", "1", 1, false, "2026-03-02"),
        )
        assertTrue(BackupCodec.validateState(badSubject).isNotEmpty())
    }

    @Test
    fun `rejects unsupported version`() {
        val state = DemoData.create(LocalDate.of(2026, 3, 2)).copy(version = 2)
        assertTrue(BackupCodec.validateState(state).isNotEmpty())
    }

    @Test
    fun `unknown pairing key is ignored`() {
        val withCode = webJson.replaceFirst("{", "{\n  \"pairingCode\": \"123456\",")
        val result = BackupCodec.validate(withCode)
        assertTrue(result is BackupValidation.Valid)
    }

    @Test
    fun `schedule import accepts zero period and partial state`() {
        val json = """
            {
              "version": 1,
              "subjects": [{"id":"mat","name":"Matematika","abbr":"M"}],
              "schedule": [{"id":"h0","weekday":1,"slot":0,"subjectId":"mat","teacher":"Nováková","room":"204","start":"07:00","end":"07:45"}],
              "settings": {"bells": [{"slot":0,"start":"07:00","end":"07:45"}]}
            }
        """.trimIndent()
        val result = BackupCodec.validateSchedule(json)
        assertTrue(result is BackupValidation.Valid)
        val state = (result as BackupValidation.Valid).state
        assertEquals(0, state.schedule.single().slot)
    }

    @Test
    fun `schedule import rejects an empty schedule`() {
        val json = """{"version":1,"subjects":[{"id":"mat","name":"Matematika","abbr":"M"}],"schedule":[]}"""
        assertTrue(BackupCodec.validateSchedule(json) is BackupValidation.Invalid)
    }

    @Test
    fun `czech date validation`() {
        assertTrue(BackupCodec.isIsoDate("2026-02-28"))
        assertTrue(!BackupCodec.isIsoDate("2026-02-30"))
        assertTrue(!BackupCodec.isIsoDate("28. 2. 2026"))
        assertTrue(BackupCodec.isTime("07:05"))
        assertTrue(!BackupCodec.isTime("7:05"))
        assertTrue(!BackupCodec.isTime("24:00"))
    }
    @Test
    fun `activity and region survive round trip`() {
        val original = DemoData.create(LocalDate.of(2026, 3, 2)).let { state ->
            state.copy(
                settings = state.settings.copy(region = "JHM"),
                activities = listOf(
                    Activity(
                        id = "act-1",
                        name = "ZUŠ · klavír",
                        weekday = 3,
                        start = "15:00",
                        end = "15:45",
                        color = 280,
                        icon = ActivityIcon.MUSIC,
                    ),
                ),
            )
        }
        val decoded = BackupCodec.decode(BackupCodec.encode(original))
        assertEquals("JHM", decoded.settings.region)
        assertEquals(1, decoded.activities.size)
        assertEquals("ZUŠ · klavír", decoded.activities.single().name)
        assertEquals(ActivityIcon.MUSIC, decoded.activities.single().icon)
        assertTrue(BackupCodec.validateState(decoded).isEmpty())
    }

    @Test
    fun `rejects duplicate ids and unique keys in every collection`() {
        val base = DemoData.create(LocalDate.of(2026, 3, 2))
        val invalidStates = listOf(
            base.copy(schedule = base.schedule + base.schedule.first()),
            base.copy(grades = base.grades + base.grades.first()),
            base.copy(exams = base.exams + base.exams.first()),
            base.copy(homework = base.homework + base.homework.first()),
            base.copy(attendance = base.attendance + base.attendance.first()),
            base.copy(reportGrades = base.reportGrades + base.reportGrades.first()),
            base.copy(activities = base.activities + base.activities.first()),
            base.copy(settings = base.settings.copy(bells = base.settings.bells + base.settings.bells.first())),
            base.copy(exceptions = listOf(DayException("2026-03-02"), DayException("2026-03-02"))),
        )
        invalidStates.forEach { state ->
            assertTrue(BackupCodec.validateState(state).isNotEmpty())
        }
    }

    @Test
    fun `rejects duplicate report grade subject and semester`() {
        val base = DemoData.create(LocalDate.of(2026, 3, 2))
        val first = base.reportGrades.first()
        val duplicate = first.copy(id = "report-duplicate")
        assertTrue(BackupCodec.validateState(base.copy(reportGrades = base.reportGrades + duplicate)).isNotEmpty())
    }

}
