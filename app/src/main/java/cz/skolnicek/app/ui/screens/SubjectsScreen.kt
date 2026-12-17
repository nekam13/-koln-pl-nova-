package cz.skolnicek.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cz.skolnicek.app.data.model.AppState
import cz.skolnicek.app.data.model.AttendanceEngine
import cz.skolnicek.app.data.model.AttendanceRecord
import cz.skolnicek.app.data.model.Grade
import cz.skolnicek.app.data.model.GradeAnalytics
import cz.skolnicek.app.data.model.Grades
import cz.skolnicek.app.data.model.ReportGrade
import cz.skolnicek.app.data.model.SchoolPeriods
import cz.skolnicek.app.data.model.Subject
import cz.skolnicek.app.data.model.TrendPeriod
import cz.skolnicek.app.ui.MainViewModel
import cz.skolnicek.app.ui.UiState
import cz.skolnicek.app.ui.components.AttendanceHeatmap
import cz.skolnicek.app.ui.components.AttendanceSummaryBlock
import cz.skolnicek.app.ui.components.ConfirmDialog
import cz.skolnicek.app.ui.components.EmptyState
import cz.skolnicek.app.ui.components.GradeTrendChart
import cz.skolnicek.app.ui.components.PageHeader
import cz.skolnicek.app.ui.components.SectionCard
import cz.skolnicek.app.ui.components.SectionTitle
import cz.skolnicek.app.ui.components.SubjectMark
import cz.skolnicek.app.ui.components.Tag
import cz.skolnicek.app.ui.components.expressiveShape
import cz.skolnicek.app.ui.components.tabular
import cz.skolnicek.app.ui.dialogs.AttendanceRecordDialog
import cz.skolnicek.app.ui.dialogs.GradeDialog
import cz.skolnicek.app.ui.dialogs.PlannedAbsenceDialog
import cz.skolnicek.app.ui.dialogs.SubjectDialog
import cz.skolnicek.app.util.Czech
import java.time.LocalDate
import java.util.UUID

@Composable
fun SubjectsScreen(ui: UiState, viewModel: MainViewModel, wide: Boolean = false) {
    val state = ui.state
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    val selected = state.subjects.firstOrNull { it.id == selectedId }

    BackHandler(enabled = selectedId != null) { selectedId = null }

    LaunchedEffect(state.subjects, selectedId) {
        if (selectedId != null && selected == null) selectedId = null
    }

    var gradeOpen by remember { mutableStateOf(false) }
    var gradeSubject by remember { mutableStateOf<String?>(null) }
    var gradeBeingEdited by remember { mutableStateOf<Grade?>(null) }
    var subjectOpen by remember { mutableStateOf(false) }
    var subjectBeingEdited by remember { mutableStateOf<Subject?>(null) }
    var deleteGrade by remember { mutableStateOf<Grade?>(null) }
    var deleteSubject by remember { mutableStateOf<Subject?>(null) }
    var attendanceEdit by remember { mutableStateOf<AttendanceRecord?>(null) }
    var plannedOpen by remember { mutableStateOf(false) }

    val detail: @Composable (Subject, Boolean) -> Unit = { subject, compact ->
        SubjectDetail(
            state = state,
            subject = subject,
            compact = compact,
            onBack = { selectedId = null },
            onEditSubject = {
                subjectBeingEdited = subject
                subjectOpen = true
            },
            onDeleteSubject = { deleteSubject = subject },
            onAddGrade = {
                gradeBeingEdited = null
                gradeSubject = subject.id
                gradeOpen = true
            },
            onEditGrade = {
                gradeBeingEdited = it
                gradeSubject = subject.id
                gradeOpen = true
            },
            onDeleteGrade = { deleteGrade = it },
            onSaveSimulated = { simulated ->
                simulated.forEach { sim ->
                    viewModel.saveGrade(
                        Grade(
                            id = UUID.randomUUID().toString(),
                            subjectId = subject.id,
                            value = sim.value,
                            weight = sim.weight,
                            date = LocalDate.now().toString(),
                        ),
                    )
                }
            },
            onSaveReport = { semester, value ->
                val existing = state.currentReportGrades.firstOrNull {
                    it.subjectId == subject.id && it.semester == semester
                }
                viewModel.saveReportGrade(
                    ReportGrade(
                        id = existing?.id ?: UUID.randomUUID().toString(),
                        subjectId = subject.id,
                        semester = semester,
                        value = value,
                        note = existing?.note.orEmpty(),
                        schoolYear = state.settings.schoolYear,
                    ),
                )
            },
            onEditAttendance = { attendanceEdit = it },
            onPlanAttendance = { plannedOpen = true },
        )
    }

    if (wide) {
        Row(Modifier.fillMaxSize()) {
            Box(Modifier.weight(0.44f).fillMaxHeight()) {
                SubjectsOverview(
                    state = state,
                    selectedId = selectedId,
                    onSelect = { selectedId = it },
                    onAddSubject = {
                        subjectBeingEdited = null
                        subjectOpen = true
                    },
                    onAddGrade = {
                        gradeBeingEdited = null
                        gradeSubject = it
                        gradeOpen = true
                    },
                )
            }
            Box(Modifier.weight(0.56f).fillMaxHeight()) {
                if (selected == null) EmptyDetail() else detail(selected, false)
            }
        }
    } else if (selected == null) {
        SubjectsOverview(
            state = state,
            selectedId = selectedId,
            onSelect = { selectedId = it },
            onAddSubject = {
                subjectBeingEdited = null
                subjectOpen = true
            },
            onAddGrade = {
                gradeBeingEdited = null
                gradeSubject = it
                gradeOpen = true
            },
        )
    } else {
        detail(selected, true)
    }

    if (gradeOpen) {
        GradeDialog(
            exam = null,
            initialSubjectId = gradeSubject,
            defaultDate = ui.selectedDate,
            subjects = state.subjects,
            grade = gradeBeingEdited,
            onDismiss = {
                gradeOpen = false
                gradeBeingEdited = null
            },
            onSave = { grade ->
                viewModel.saveGrade(grade)
                gradeOpen = false
                gradeBeingEdited = null
            },
            onDelete = gradeBeingEdited?.let { item ->
                {
                    deleteGrade = item
                    gradeOpen = false
                    gradeBeingEdited = null
                }
            },
        )
    }

    if (subjectOpen) {
        SubjectDialog(
            subject = subjectBeingEdited,
            onDismiss = { subjectOpen = false },
            onSave = {
                viewModel.saveSubject(it)
                subjectOpen = false
            },
            onDelete = subjectBeingEdited?.let { subject ->
                {
                    deleteSubject = subject
                    subjectOpen = false
                }
            },
        )
    }

    if (plannedOpen) {
        PlannedAbsenceDialog(
            state = state,
            defaultDate = ui.selectedDate,
            onDismiss = { plannedOpen = false },
            onSave = { from, to, subjectId, slot, note ->
                viewModel.planAttendance(from, to, subjectId, slot, note)
                plannedOpen = false
            },
        )
    }

    attendanceEdit?.let { record ->
        AttendanceRecordDialog(
            record = record,
            subjectName = state.subjectName(record.subjectId),
            onDismiss = { attendanceEdit = null },
            onSave = {
                viewModel.saveAttendance(it)
                attendanceEdit = null
            },
            onDelete = {
                viewModel.deleteAttendance(it)
                attendanceEdit = null
            },
        )
    }

    deleteGrade?.let { grade ->
        ConfirmDialog(
            title = "Smazat známku?",
            text = "Známka ${grade.value}${if (grade.star) "*" else ""} bude odstraněna. Můžeš ji hned vrátit tlačítkem Zpět.",
            confirmLabel = "Smazat",
            destructive = true,
            onConfirm = {
                viewModel.deleteGrade(grade.id)
                deleteGrade = null
            },
            onDismiss = { deleteGrade = null },
        )
    }

    deleteSubject?.let { subject ->
        val grades = state.grades.count { it.subjectId == subject.id }
        val exams = state.exams.count { it.subjectId == subject.id }
        val homework = state.homework.count { it.subjectId == subject.id }
        val attendance = state.attendance.count { it.subjectId == subject.id }
        ConfirmDialog(
            title = "Smazat předmět?",
            text = "Opravdu smazat předmět ${subject.name} včetně $grades známek, $exams písemek, " +
                "$homework domácích úkolů a $attendance záznamů docházky?",
            confirmLabel = "Smazat předmět",
            destructive = true,
            onConfirm = {
                viewModel.deleteSubject(subject)
                selectedId = null
                deleteSubject = null
            },
            onDismiss = { deleteSubject = null },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubjectsOverview(
    state: AppState,
    selectedId: String?,
    onSelect: (String) -> Unit,
    onAddSubject: () -> Unit,
    onAddGrade: (String) -> Unit,
) {
    val currentGrades = state.currentGrades
    val overall = remember(currentGrades) { Grades.weightedAverage(currentGrades) }
    var trendPeriod by rememberSaveable { mutableStateOf(TrendPeriod.WEEK.name) }
    var trendSubject by rememberSaveable { mutableStateOf<String?>(null) }
    val period = TrendPeriod.entries.firstOrNull { it.name == trendPeriod } ?: TrendPeriod.WEEK
    val buckets = remember(currentGrades, period, trendSubject) {
        GradeAnalytics.trend(currentGrades, period, LocalDate.now(), trendSubject)
    }
    val attendanceSummary = remember(state.currentAttendance, state.settings.attendance, state.schedule) {
        if (state.settings.attendance.enabled) AttendanceEngine.summary(state, null) else null
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("subjects-list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            PageHeader(
                title = "Předměty",
                eyebrow = "Přehled, který drží krok",
                subtitle = "${SchoolPeriods.label(state.settings)} · průměry, vývoj a absence na jednom místě.",
                actions = {
                    FilledTonalButton(onClick = onAddSubject) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Předmět")
                    }
                },
            )
        }
        item {
            SectionCard(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(
                        modifier = Modifier
                            .size(86.dp)
                            .background(MaterialTheme.colorScheme.primaryContainer, expressiveShape(overall?.hashCode() ?: 5)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            Grades.formatAverage(overall),
                            style = MaterialTheme.typography.headlineMedium.tabular(),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                    Column {
                        Text("Celkový vážený průměr", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${currentGrades.size} ${Czech.grades(currentGrades.size)} · ${state.subjects.size} ${Czech.subjects(state.subjects.size)}",
                            style = MaterialTheme.typography.bodySmall.tabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            "Hvězdička je jen pro radost, výpočet nemění.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        item {
            SectionCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Insights, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Vývoj známek", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 8.dp)) {
                    TrendPeriod.entries.forEach { option ->
                        FilterChip(
                            selected = period == option,
                            onClick = { trendPeriod = option.name },
                            label = { Text(option.label) },
                        )
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 4.dp),
                ) {
                    FilterChip(
                        selected = trendSubject == null,
                        onClick = { trendSubject = null },
                        label = { Text("Všechny") },
                    )
                    state.subjects.forEach { subject ->
                        FilterChip(
                            selected = trendSubject == subject.id,
                            onClick = { trendSubject = subject.id },
                            label = { Text(subject.abbr) },
                        )
                    }
                }
                GradeTrendChart(buckets, Modifier.padding(top = 6.dp))
            }
        }
        attendanceSummary?.let { summary ->
            item {
                SectionCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Event, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Absence", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    }
                    AttendanceSummaryBlock(summary, Modifier.padding(top = 8.dp))
                    AttendanceHeatmap(state, modifier = Modifier.padding(top = 10.dp))
                }
            }
        }
        item {
            SectionTitle(
                title = "Předměty",
                trailing = "${state.subjects.size} ${Czech.subjects(state.subjects.size)}",
            )
        }
        if (state.subjects.isEmpty()) {
            item {
                SectionCard {
                    EmptyState(
                        icon = Icons.AutoMirrored.Rounded.MenuBook,
                        title = "Přidej první předmět",
                        text = "Ke každému předmětu můžeš psát známky s váhou 1 až 10 a sledovat průměr.",
                        actionLabel = "Přidat předmět",
                        onAction = onAddSubject,
                    )
                }
            }
        } else {
            items(state.subjects, key = { it.id }) { subject ->
                SubjectSummaryCard(
                    state = state,
                    subject = subject,
                    selected = selectedId == subject.id,
                    onClick = { onSelect(subject.id) },
                    onAddGrade = { onAddGrade(subject.id) },
                )
            }
        }
        item {
            TextButton(onClick = onAddSubject, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Přidat další předmět")
            }
        }
    }
}

@Composable
private fun SubjectSummaryCard(
    state: AppState,
    subject: Subject,
    selected: Boolean,
    onClick: () -> Unit,
    onAddGrade: () -> Unit,
) {
    val grades = state.currentGrades.filter { it.subjectId == subject.id }
    val average = remember(grades) { Grades.weightedAverage(grades) }
    val attendance = remember(state.currentAttendance, state.schedule, subject.id, state.settings.attendance) {
        if (state.settings.attendance.enabled) AttendanceEngine.summary(state, subject.id) else null
    }
    val report = state.currentReportGrades.firstOrNull {
        it.subjectId == subject.id && it.semester == state.settings.semester
    }
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SubjectMark(subject)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(subject.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "${grades.size} ${Czech.grades(grades.size)}" +
                            (report?.value?.let { " · vysvědčení $it" } ?: ""),
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        Grades.formatAverage(average),
                        style = MaterialTheme.typography.headlineSmall.tabular(),
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        if (average == null) "bez průměru" else "vážený průměr",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (attendance != null) {
                    Tag(
                        AttendanceEngine.compactText(attendance),
                        container = if (attendance.overThreshold) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        },
                        content = if (attendance.overThreshold) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        },
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Spacer(Modifier.weight(1f))
                FilledTonalButton(onClick = onAddGrade) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Známka")
                }
            }
        }
    }
}
