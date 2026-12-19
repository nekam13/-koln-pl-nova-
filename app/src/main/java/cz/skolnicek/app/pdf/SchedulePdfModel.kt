package cz.skolnicek.app.pdf

import cz.skolnicek.app.data.model.AppState
import cz.skolnicek.app.data.model.ScheduleEngine
import cz.skolnicek.app.data.model.SubjectColors
import cz.skolnicek.app.util.Czech
import java.time.LocalDate
import java.text.Collator
import java.time.format.DateTimeFormatter

/** Datový model týdenní mřížky. Drží se mimo Android, aby šel snadno testovat. */
data class SchedulePdfDocument(
    val weekStartIso: String,
    val weekEndIso: String,
    val schoolYear: String,
    val weekLabel: String,
    val days: List<SchedulePdfDay>,
    val rows: List<SchedulePdfRow>,
    val legend: List<SchedulePdfLegendItem>,
)

data class SchedulePdfDay(
    val dateIso: String,
    val name: String,
    val dateLabel: String,
    val holiday: String?,
    val groups: List<SchedulePdfGroup>,
)

data class SchedulePdfGroup(
    val subjectId: String,
    val subjectName: String,
    val abbr: String,
    val teacher: String,
    val room: String,
    val start: String,
    val end: String,
    val slot: Int,
    val endSlot: Int,
    val note: String,
    val changed: Boolean,
    val dropped: Boolean,
    val background: Int,
    val foreground: Int,
)

data class SchedulePdfRow(
    val slot: Int,
    val label: String,
    val time: String,
)

data class SchedulePdfLegendItem(
    val name: String,
    val background: Int,
    val foreground: Int,
)

object SchedulePdfModel {

    fun build(state: AppState, weekStart: LocalDate): SchedulePdfDocument {
        val monday = ScheduleEngine.weekStart(weekStart)
        val days = (0L..4L).map { offset ->
            val date = monday.plusDays(offset)
            val schedule = ScheduleEngine.scheduleForDate(state, date)
            val groups = ScheduleEngine.groupLessons(schedule.lessons).map { group ->
                val lesson = group.lesson
                val subject = state.subject(lesson.subjectId)
                val palette = SubjectColors.paletteFor(subject.name)
                SchedulePdfGroup(
                    subjectId = subject.id,
                    subjectName = subject.name,
                    abbr = subject.abbr,
                    teacher = lesson.teacher,
                    room = lesson.room,
                    start = lesson.start,
                    end = group.end,
                    slot = lesson.slot,
                    endSlot = group.secondSlot ?: lesson.slot,
                    note = lesson.note,
                    changed = lesson.changed,
                    dropped = lesson.dropped,
                    background = if (lesson.dropped) DROPPED_BACKGROUND else palette.lightContainer,
                    foreground = if (lesson.dropped) DROPPED_FOREGROUND else palette.lightContent,
                )
            }
            SchedulePdfDay(
                dateIso = date.toString(),
                name = ScheduleEngine.fullDay(date.dayOfWeek.value),
                dateLabel = date.format(DateTimeFormatter.ofPattern("d. M.", Czech.locale)),
                holiday = schedule.holiday?.name,
                groups = groups,
            )
        }

        val allGroups = days.flatMap { it.groups }
        val rows = rowsFor(state, allGroups)
        val collator = Collator.getInstance(Czech.locale)
        val legend = allGroups
            .distinctBy { it.subjectName }
            .sortedWith(compareBy(collator) { it.subjectName })
            .map { SchedulePdfLegendItem(it.subjectName, it.background, it.foreground) }

        return SchedulePdfDocument(
            weekStartIso = monday.toString(),
            weekEndIso = monday.plusDays(4).toString(),
            schoolYear = state.settings.schoolYear.ifBlank { "Školní rok" },
            weekLabel = weekLabel(monday),
            days = days,
            rows = rows,
            legend = legend,
        )
    }

    fun weekLabel(monday: LocalDate): String {
        val friday = monday.plusDays(4)
        val label = if (monday.month == friday.month) {
            "${monday.dayOfMonth}.–${friday.dayOfMonth}. ${friday.format(DateTimeFormatter.ofPattern("LLLL yyyy", Czech.locale))}"
        } else {
            "${monday.dayOfMonth}. ${monday.format(DateTimeFormatter.ofPattern("LLL", Czech.locale))} – " +
                "${friday.dayOfMonth}. ${friday.format(DateTimeFormatter.ofPattern("LLL yyyy", Czech.locale))}"
        }
        return label.replaceFirstChar { it.uppercase(Czech.locale) }
    }

    private fun rowsFor(state: AppState, groups: List<SchedulePdfGroup>): List<SchedulePdfRow> {
        if (groups.isEmpty()) return emptyList()
        val minSlot = groups.minOf { it.slot }
        val maxSlot = groups.maxOf { it.endSlot }
        val bells = state.settings.bells.associateBy { it.slot }
        return (minSlot..maxSlot).map { slot ->
            val bell = bells[slot]
            val sample = groups.firstOrNull { it.slot <= slot && it.endSlot >= slot }
            SchedulePdfRow(
                slot = slot,
                label = "H$slot",
                time = when {
                    bell != null -> "${bell.start}–${bell.end}"
                    sample != null -> "${sample.start}–${sample.end}"
                    else -> ""
                },
            )
        }
    }

    private const val DROPPED_BACKGROUND = 0xFFE9E6EE.toInt()
    private const val DROPPED_FOREGROUND = 0xFF6F6978.toInt()
}
