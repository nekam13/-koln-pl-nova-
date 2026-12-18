package cz.skolnicek.app.data.model

import java.time.LocalDate
import java.util.UUID

object DemoData {

    val subjectIds: Set<String> = setOf("mat", "ces", "ang", "inf", "dej", "fyz")

    fun defaultBells(): List<Bell> = (0..9).map { index ->
        Bell(
            slot = index,
            start = "%02d:00".format(7 + index),
            end = "%02d:45".format(7 + index),
        )
    }

    fun emptyState(today: LocalDate = LocalDate.now()): AppState = AppState(
        settings = SchoolPeriods.normalize(
            AppSettings(
                schoolYearEnd = schoolYearEnd(today),
                semester = SchoolPeriods.semesterFor(schoolYearEnd(today), today),
                bells = defaultBells(),
                notifications = NotificationSettings(),
            ),
            today,
        ),
    )

    fun create(today: LocalDate = LocalDate.now()): AppState {
        val subjects = listOf(
            Subject("mat", "Matematika", "M"),
            Subject("ces", "Český jazyk", "ČJ"),
            Subject("ang", "Anglický jazyk", "AJ"),
            Subject("inf", "Informatika", "INF"),
            Subject("dej", "Dějepis", "D"),
            Subject("fyz", "Fyzika", "F"),
        )

        val teacherRoom = listOf(
            Triple("mat", "Nováková", "204"),
            Triple("ces", "Svoboda", "108"),
            Triple("ang", "Dvořák", "305"),
            Triple("inf", "Král", "PC 2"),
            Triple("fyz", "Beneš", "212"),
            Triple("dej", "Černá", "107"),
        )

        val weekPattern = mapOf(
            1 to listOf(0, 1, 2, 3, 0),
            2 to listOf(2, 0, 4, 1, 5),
            3 to listOf(1, 3, 0, 0, 2),
            4 to listOf(0, 4, 2, 3, 5),
            5 to listOf(5, 1, 0, 2),
        )

        val schedule = mutableListOf<Lesson>()
        for ((weekday, pattern) in weekPattern) {
            pattern.forEachIndexed { index, subjectIndex ->
                val (subjectId, teacher, room) = teacherRoom[subjectIndex]
                schedule += Lesson(
                    id = "d-$weekday-$index",
                    weekday = weekday,
                    slot = index + 1,
                    subjectId = subjectId,
                    teacher = teacher,
                    room = room,
                    start = "%02d:00".format(8 + index),
                    end = "%02d:45".format(8 + index),
                )
            }
        }

        val examDate = nextExamDate(today)
        val examWeekday = if (examDate.dayOfWeek.value == 7) 7 else examDate.dayOfWeek.value
        val subjectLesson = schedule.firstOrNull { it.subjectId == "mat" && it.weekday == examWeekday }

        var exceptionDate = today
        while (exceptionDate.dayOfWeek.value > 5) exceptionDate = exceptionDate.plusDays(1)
        val exceptionLesson = schedule.firstOrNull {
            it.subjectId == "inf" && it.weekday == exceptionDate.dayOfWeek.value
        }

        val settings = SchoolPeriods.normalize(
            AppSettings(
                schoolYearEnd = schoolYearEnd(today),
                semester = SchoolPeriods.semesterFor(schoolYearEnd(today), today),
                bells = defaultBells(),
                notifications = NotificationSettings(),
                attendance = AttendanceSettings(
                    enabled = true,
                    scope = AttendanceScope.SCHOOL_YEAR,
                    thresholdPercent = 20,
                ),
            ),
            today,
        )
        val periodId = SchoolPeriods.periodId(settings)

        val attendance = buildList {
            var back = 1
            while (back <= 8 && size < 5) {
                val day = today.minusDays(back.toLong())
                val lessons = ScheduleEngine.lessonsForDate(
                    AppState(subjects = subjects, schedule = schedule, settings = settings),
                    day,
                ).filter { !it.dropped }
                lessons.take(2).forEachIndexed { index, lesson ->
                    if (size < 5) {
                        add(
                            AttendanceRecord(
                                id = UUID.randomUUID().toString(),
                                date = day.toString(),
                                subjectId = lesson.subjectId,
                                lessonId = lesson.sourceId,
                                slot = lesson.slot,
                                status = if (index == 0) AttendanceStatus.ABSENT else AttendanceStatus.LATE,
                                note = if (index == 0) "Nemoc" else "Autobus",
                                schoolYear = settings.schoolYear,
                            ),
                        )
                    }
                }
                back++
            }
        }

        val exceptions = if (exceptionLesson != null) {
            listOf(
                DayException(
                    date = exceptionDate.toString(),
                    lessons = listOf(
                        LessonChange(
                            sourceId = exceptionLesson.id,
                            teacher = "Novotný",
                            room = "Laboratoř",
                            note = "Praktické cvičení",
                        ),
                    ),
                ),
            )
        } else {
            emptyList()
        }

        return AppState(
            subjects = subjects,
            schedule = schedule,
            exceptions = exceptions,
            grades = listOf(
                Grade(UUID.randomUUID().toString(), "mat", "2", 3, false, today.toString(), periodId, note = "Ústní zkoušení"),
                Grade(UUID.randomUUID().toString(), "mat", "1-", 2, true, today.toString(), periodId),
                Grade(UUID.randomUUID().toString(), "ces", "2-", 2, false, today.toString(), periodId),
                Grade(UUID.randomUUID().toString(), "ang", "1", 1, false, today.toString(), periodId),
            ),
            exams = listOf(
                Exam(
                    id = UUID.randomUUID().toString(),
                    title = "Písemka z matematiky",
                    description = "Kapitola: lineární rovnice",
                    subjectId = "mat",
                    date = examDate.toString(),
                    lessonId = subjectLesson?.id,
                    periodId = periodId,
                ),
            ),
            homework = listOf(
                Homework(
                    id = UUID.randomUUID().toString(),
                    title = "Pracovní list – lineární rovnice",
                    description = "Dopočítat příklady 1–5 a připravit si sešit.",
                    subjectId = "mat",
                    date = examDate.toString(),
                    lessonId = subjectLesson?.id,
                    periodId = periodId,
                ),
            ),
            attendance = attendance,
            activities = listOf(
                Activity(
                    id = "act-fotbal",
                    name = "Fotbal",
                    weekday = 2,
                    start = "17:00",
                    end = "18:30",
                    place = "Hřiště u školy",
                    note = "Trénink",
                    color = 140,
                    icon = ActivityIcon.SPORT,
                ),
                Activity(
                    id = "act-zus",
                    name = "ZUŠ · klavír",
                    weekday = 3,
                    start = "15:00",
                    end = "15:45",
                    place = "ZUŠ",
                    color = 280,
                    icon = ActivityIcon.MUSIC,
                ),
                Activity(
                    id = "act-robot",
                    name = "Kroužek robotiky",
                    weekday = 5,
                    start = "15:00",
                    end = "16:00",
                    place = "Dílna",
                    color = 210,
                    icon = ActivityIcon.CLUB,
                ),
            ),
            reportGrades = listOf(
                ReportGrade(UUID.randomUUID().toString(), "mat", 1, "1", "Vysvědčení", settings.schoolYear),
                ReportGrade(UUID.randomUUID().toString(), "ces", 1, "2", "Vysvědčení", settings.schoolYear),
            ),
            settings = settings,
        )
    }

    fun schoolYearEnd(today: LocalDate): String {
        val year = today.year + if (today.monthValue >= 7) 1 else 0
        return LocalDate.of(year, 6, 30).toString()
    }

    /** Nejbližší pondělí, a když je dnes pondělí, tak středa (stejně jako webový prototyp). */
    fun nextExamDate(today: LocalDate): LocalDate {
        val sundayBased = today.dayOfWeek.value % 7
        val raw = (8 - sundayBased) % 7
        val offset = if (raw == 0) 2 else raw
        return today.plusDays(offset.toLong())
    }
}
