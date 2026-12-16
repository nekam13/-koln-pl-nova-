package cz.skolnicek.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BeachAccess
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cz.skolnicek.app.data.model.Exam
import cz.skolnicek.app.data.model.ResolvedLesson
import cz.skolnicek.app.data.model.ScheduleEngine
import cz.skolnicek.app.ui.MainViewModel
import cz.skolnicek.app.ui.UiState
import cz.skolnicek.app.ui.components.CalendarStrip
import cz.skolnicek.app.ui.components.ConfirmDialog
import cz.skolnicek.app.ui.components.DragContainer
import cz.skolnicek.app.ui.components.DragDropState
import cz.skolnicek.app.ui.components.EmptyState
import cz.skolnicek.app.ui.components.ExamCard
import cz.skolnicek.app.ui.components.LessonCard
import cz.skolnicek.app.ui.components.PageHeader
import cz.skolnicek.app.ui.components.SectionCard
import cz.skolnicek.app.ui.components.SectionTitle
import cz.skolnicek.app.ui.components.Tag
import cz.skolnicek.app.ui.dialogs.ExamDialog
import cz.skolnicek.app.ui.dialogs.GradeDialog
import cz.skolnicek.app.ui.dialogs.LessonEditorSheet
import cz.skolnicek.app.ui.dialogs.SubjectDialog
import cz.skolnicek.app.util.Czech
import java.time.LocalDate

@Composable
fun ScheduleScreen(ui: UiState, viewModel: MainViewModel) {
    val state = ui.state
    val date = ui.selectedDate
    val day = remember(state, date) { ScheduleEngine.scheduleForDate(state, date) }
    val showingNormal = ui.showHolidaySchedule && day.holiday != null
    val lessons = remember(state, date, showingNormal) {
        if (showingNormal) ScheduleEngine.baseLessons(state, date.dayOfWeek.value) else day.lessons
    }
    val groups = remember(lessons) { ScheduleEngine.groupLessons(lessons) }
    val examsToday = remember(state.currentExams, date) {
        state.currentExams.filter { it.date == date.toString() && it.gradeId == null }
    }
    val attached = remember(state, date) { ScheduleEngine.attachExams(state, date) }
    val dragState = remember { DragDropState() }
    dragState.onDrop = { item, target ->
        when {
            item.kind == cz.skolnicek.app.ui.components.DragKind.EXAM && target.startsWith("date:") -> {
                val targetDate = ScheduleEngine.parseDate(target.removePrefix("date:"))
                if (targetDate != null) viewModel.moveExam(item.key, targetDate)
            }
            item.kind == cz.skolnicek.app.ui.components.DragKind.EXAM && target.startsWith("lesson:") -> {
                viewModel.moveExam(item.key, date, target.removePrefix("lesson:"))
            }
            item.kind == cz.skolnicek.app.ui.components.DragKind.LESSON && target.startsWith("lesson:") -> {
                viewModel.moveLesson(date, item.key, target.removePrefix("lesson:"))
            }
        }
    }

    var editorOpen by remember { mutableStateOf(false) }
    var editorLesson by remember { mutableStateOf<ResolvedLesson?>(null) }
    var editorNew by remember { mutableStateOf(false) }
    var examOpen by remember { mutableStateOf(false) }
    var examBeingEdited by remember { mutableStateOf<Exam?>(null) }
    var gradeOpen by remember { mutableStateOf(false) }
    var gradeExam by remember { mutableStateOf<Exam?>(null) }
    var subjectOpen by remember { mutableStateOf(false) }
    var examToDelete by remember { mutableStateOf<Exam?>(null) }
    val hasSubjects = state.subjects.isNotEmpty()

    DragContainer(dragState, Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                PageHeader(
                    title = "Tvůj rozvrh",
                    eyebrow = ScheduleEngine.weekdayAndDate(date),
                    subtitle = "Všechny dnešní plány na jednom místě.",
                    actions = {
                        if (hasSubjects) {
                            OutlinedButton(onClick = {
                                editorLesson = null
                                editorNew = true
                                editorOpen = true
                            }) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Přidat hodinu")
                            }
                        } else {
                            OutlinedButton(onClick = { subjectOpen = true }) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Přidat předmět")
                            }
                        }
                    },
                )
            }
            item {
                CalendarStrip(
                    weekStart = ui.weekStart,
                    selectedDate = date,
                    dragState = dragState,
                    onSelectDate = viewModel::selectDate,
                    onPreviousWeek = viewModel::previousWeek,
                    onNextWeek = viewModel::nextWeek,
                    onToday = viewModel::today,
                )
            }
            item {
                SectionTitle(
                    title = "Vyučování",
                    trailing = if (lessons.isEmpty()) null else "${lessons.size} ${Czech.lessons(lessons.size)}",
                )
            }
            when {
                day.holiday != null && !showingNormal -> item {
                    HolidayCard(
                        name = day.holiday!!.name,
                        from = day.holiday!!.from,
                        to = day.holiday!!.to,
                        onShowNormal = viewModel::showNormalSchedule,
                    )
                }
                groups.isEmpty() -> item {
                    SectionCard {
                        val schoolDay = ScheduleEngine.isSchoolDay(date)
                        EmptyState(
                            icon = if (schoolDay) Icons.Rounded.WbSunny else Icons.Rounded.BeachAccess,
                            title = when {
                                !hasSubjects -> "Nejprve si přidej předmět"
                                schoolDay -> "Žádné hodiny v rozvrhu"
                                else -> "Víkendový klid"
                            },
                            text = when {
                                !hasSubjects -> "Předměty najdeš i v záložce Známky. Pak můžeš sestavit rozvrh."
                                schoolDay -> "Přidej si mimořádnou hodinu, nebo uprav svůj výchozí rozvrh v nastavení."
                                else -> "Na víkend nemáš naplánované vyučování."
                            },
                            actionLabel = when {
                                !hasSubjects -> "Přidat předmět"
                                schoolDay -> "Přidat mimořádnou hodinu"
                                else -> null
                            },
                            onAction = when {
                                !hasSubjects -> ({ subjectOpen = true })
                                schoolDay -> ({
                                    editorLesson = null
                                    editorNew = true
                                    editorOpen = true
                                })
                                else -> null
                            },
                        )
                    }
                }
                else -> items(groups, key = { it.lesson.sourceId }) { group ->
                    val subject = state.subject(group.lesson.subjectId)
                    val groupExams = examsToday.filter {
                        it.lessonId == group.lesson.sourceId ||
                            (it.lessonId == null && it.subjectId == group.lesson.subjectId)
                    }
                    LessonCard(
                        group = group,
                        subject = subject,
                        exams = groupExams,
                        dragState = dragState,
                        onClick = {
                            editorLesson = group.lesson
                            editorNew = false
                            editorOpen = true
                        },
                    )
                }
            }
            if (showingNormal) {
                item {
                    Text(
                        "Běžný rozvrh · pro tento den platí volno.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (examsToday.isNotEmpty()) {
                item { SectionTitle("Písemky v tento den") }
                items(examsToday, key = { it.id }) { exam ->
                    ExamCard(
                        exam = exam,
                        subject = state.subject(exam.subjectId),
                        lesson = attached.firstOrNull { it.exam.id == exam.id }?.lesson,
                        dragState = dragState,
                        onEdit = {
                            examBeingEdited = exam
                            examOpen = true
                        },
                        onGrade = {
                            gradeExam = exam
                            gradeOpen = true
                        },
                        onDelete = { examToDelete = exam },
                    )
                }
            }
            if (examsToday.isEmpty() && groups.isNotEmpty()) {
                item {
                    OutlinedButton(
                        onClick = {
                            examBeingEdited = null
                            examOpen = true
                        },
                    ) {
                        Icon(Icons.Rounded.EditNote, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Naplánovat písemku na tento den")
                    }
                }
            }
        }
    }

    if (editorOpen) {
        LessonEditorSheet(
            lesson = editorLesson,
            date = date,
            subjects = state.subjects,
            bells = state.settings.bells,
            isNew = editorNew,
            onDismiss = { editorOpen = false },
            onSave = { change ->
                viewModel.saveLessonChange(date, change, change.extra)
                editorOpen = false
            },
            onReset = {
                editorLesson?.let { viewModel.resetLessonChange(date, it.sourceId) }
                editorOpen = false
            },
            onDelete = {
                editorLesson?.let { viewModel.deleteExtraLesson(date, it.id) }
                editorOpen = false
            },
        )
    }

    if (examOpen) {
        val deleteAction = examBeingEdited?.let { exam ->
            {
                viewModel.deleteExam(exam.id)
                examOpen = false
            }
        }
        ExamDialog(
            exam = examBeingEdited,
            defaultDate = date,
            subjects = state.subjects,
            onDismiss = { examOpen = false },
            onSave = {
                viewModel.saveExam(it)
                examOpen = false
            },
            onDelete = deleteAction,
        )
    }

    examToDelete?.let { exam ->
        ConfirmDialog(
            title = "Smazat písemku?",
            text = "Písemka „${exam.title}“ bude odstraněna. Známky zůstanou zachované.",
            confirmLabel = "Smazat",
            destructive = true,
            onConfirm = {
                viewModel.deleteExam(exam.id)
                examToDelete = null
            },
            onDismiss = { examToDelete = null },
        )
    }

    if (subjectOpen) {
        SubjectDialog(
            subject = null,
            onDismiss = { subjectOpen = false },
            onSave = {
                viewModel.saveSubject(it)
                subjectOpen = false
            },
        )
    }

    if (gradeOpen) {
        GradeDialog(
            exam = gradeExam,
            initialSubjectId = null,
            defaultDate = date,
            subjects = state.subjects,
            onDismiss = { gradeOpen = false },
            onSave = { grade ->
                val exam = gradeExam
                if (exam != null) viewModel.finishExam(exam, grade) else viewModel.saveGrade(grade)
                gradeOpen = false
            },
        )
    }
}

@Composable
private fun HolidayCard(name: String, from: String, to: String, onShowNormal: () -> Unit) {
    val fromText = ScheduleEngine.parseDate(from)?.let(ScheduleEngine::formattedDateShort) ?: from
    val toText = ScheduleEngine.parseDate(to)?.let(ScheduleEngine::formattedDateShort) ?: to
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Rounded.BeachAccess,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Tag("Volno · $fromText – $toText")
                Spacer(Modifier.height(6.dp))
                Text(name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            }
        }
        Text(
            "Užij si volno! Pro tento den nejsou naplánované žádné vyučovací hodiny.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 10.dp),
        )
        TextButton(onClick = onShowNormal, modifier = Modifier.padding(top = 4.dp)) {
            Text("Zobrazit běžný rozvrh")
        }
    }
}
