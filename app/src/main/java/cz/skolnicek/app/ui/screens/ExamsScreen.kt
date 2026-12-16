package cz.skolnicek.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cz.skolnicek.app.data.model.Exam
import cz.skolnicek.app.data.model.ScheduleEngine
import cz.skolnicek.app.ui.MainViewModel
import cz.skolnicek.app.ui.UiState
import cz.skolnicek.app.ui.components.ConfirmDialog
import cz.skolnicek.app.ui.components.EmptyState
import cz.skolnicek.app.ui.components.ExamCard
import cz.skolnicek.app.ui.components.PageHeader
import cz.skolnicek.app.ui.components.SectionCard
import cz.skolnicek.app.ui.components.SectionTitle
import cz.skolnicek.app.ui.dialogs.ExamDialog
import cz.skolnicek.app.ui.dialogs.GradeDialog
import cz.skolnicek.app.util.Czech

@Composable
fun ExamsScreen(ui: UiState, viewModel: MainViewModel) {
    val state = ui.state
    val active = remember(state.currentExams) { state.currentExams.filter { it.gradeId == null }.sortedBy { it.date } }
    val done = remember(state.currentExams) { state.currentExams.filter { it.gradeId != null }.sortedByDescending { it.date } }

    var examOpen by remember { mutableStateOf(false) }
    var examBeingEdited by remember { mutableStateOf<Exam?>(null) }
    var gradeOpen by remember { mutableStateOf(false) }
    var gradeExam by remember { mutableStateOf<Exam?>(null) }
    var deleteTarget by remember { mutableStateOf<Exam?>(null) }

    val listState = rememberLazyListState()
    val fabExpanded by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < 64
        }
    }

    Scaffold(
        floatingActionButton = {
            if (state.subjects.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = {
                        examBeingEdited = null
                        examOpen = true
                    },
                    expanded = fabExpanded,
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text("Přidat písemku") },
                )
            }
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { inner ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(inner),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                PageHeader(
                    title = "Písemky",
                    eyebrow = "Plánování bez stresu",
                    subtitle = "Připrav se včas. Písemka se sama přichytí k hodině svého předmětu.",
                )
            }
            item {
                SectionTitle(
                    title = "Čeká tě",
                    trailing = if (active.isEmpty()) null else "${active.size} ${Czech.exams(active.size)}",
                )
            }
            if (active.isEmpty()) {
                item {
                    SectionCard {
                        EmptyState(
                            icon = Icons.Rounded.EditNote,
                            title = "Žádné naplánované písemky",
                            text = "Volný prostor na nové výzvy.",
                            actionLabel = if (state.subjects.isEmpty()) "Nejprve přidej předmět" else "Naplánovat písemku",
                            onAction = if (state.subjects.isEmpty()) null else ({
                                examBeingEdited = null
                                examOpen = true
                            }),
                        )
                    }
                }
            } else {
                items(active, key = { it.id }) { exam ->
                    val lesson = ScheduleEngine.parseDate(exam.date)?.let { date ->
                        ScheduleEngine.attachExams(state, date).firstOrNull { it.exam.id == exam.id }?.lesson
                    }
                    ExamCard(
                        exam = exam,
                        subject = state.subject(exam.subjectId),
                        lesson = lesson,
                        dragState = null,
                        onEdit = {
                            examBeingEdited = exam
                            examOpen = true
                        },
                        onGrade = {
                            gradeExam = exam
                            gradeOpen = true
                        },
                        onDelete = { deleteTarget = exam },
                    )
                }
            }
            item {
                SectionTitle(
                    title = "Dokončené",
                    trailing = if (done.isEmpty()) null else "${done.size} ${Czech.exams(done.size)}",
                )
            }
            if (done.isEmpty()) {
                item {
                    Text(
                        "Po dopsání písemky ji uzavři výslednou známkou.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                items(done, key = { it.id }) { exam ->
                    ExamCard(
                        exam = exam,
                        subject = state.subject(exam.subjectId),
                        lesson = null,
                        dragState = null,
                        completed = true,
                    )
                }
            }
        }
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
            defaultDate = ui.selectedDate,
            subjects = state.subjects,
            onDismiss = { examOpen = false },
            onSave = {
                viewModel.saveExam(it)
                examOpen = false
            },
            onDelete = deleteAction,
        )
    }

    if (gradeOpen) {
        GradeDialog(
            exam = gradeExam,
            initialSubjectId = null,
            defaultDate = ui.selectedDate,
            subjects = state.subjects,
            onDismiss = { gradeOpen = false },
            onSave = { grade ->
                val exam = gradeExam
                if (exam != null) viewModel.finishExam(exam, grade) else viewModel.saveGrade(grade)
                gradeOpen = false
            },
        )
    }

    deleteTarget?.let { exam ->
        ConfirmDialog(
            title = "Smazat písemku?",
            text = "Písemka „${exam.title}“ bude odstraněna. Známky zůstanou zachované.",
            confirmLabel = "Smazat",
            destructive = true,
            onConfirm = {
                viewModel.deleteExam(exam.id)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null },
        )
    }
}
