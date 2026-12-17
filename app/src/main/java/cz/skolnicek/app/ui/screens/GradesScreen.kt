package cz.skolnicek.app.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cz.skolnicek.app.data.model.Grade
import cz.skolnicek.app.data.model.Grades
import cz.skolnicek.app.data.model.ScheduleEngine
import cz.skolnicek.app.data.model.SchoolPeriods
import cz.skolnicek.app.data.model.Subject
import cz.skolnicek.app.ui.MainViewModel
import cz.skolnicek.app.ui.UiState
import cz.skolnicek.app.ui.components.ConfirmDialog
import cz.skolnicek.app.ui.components.EmptyState
import cz.skolnicek.app.ui.components.PageHeader
import cz.skolnicek.app.ui.components.SectionCard
import cz.skolnicek.app.ui.components.SectionTitle
import cz.skolnicek.app.ui.components.SubjectMark
import cz.skolnicek.app.ui.components.Tag
import cz.skolnicek.app.ui.components.expressiveShape
import cz.skolnicek.app.ui.dialogs.GradeDialog
import cz.skolnicek.app.ui.dialogs.SubjectDialog
import cz.skolnicek.app.util.Czech

@Composable
fun GradesScreen(ui: UiState, viewModel: MainViewModel) {
    val state = ui.state
    val currentGrades = state.currentGrades
    val overall = remember(currentGrades) { Grades.weightedAverage(currentGrades) }

    var gradeOpen by remember { mutableStateOf(false) }
    var gradeSubject by remember { mutableStateOf<String?>(null) }
    var subjectOpen by remember { mutableStateOf(false) }
    var subjectBeingEdited by remember { mutableStateOf<Subject?>(null) }
    var deleteGrade by remember { mutableStateOf<Grade?>(null) }
    var deleteSubject by remember { mutableStateOf<Subject?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("grades-list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            PageHeader(
                title = "Známky",
                eyebrow = "Malé kroky, velký přehled",
                subtitle = "${SchoolPeriods.label(state.settings)} · vážené průměry se počítají automaticky.",
                actions = {
                    FilledTonalButton(onClick = {
                        subjectBeingEdited = null
                        subjectOpen = true
                    }) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Předmět")
                    }
                    FilledTonalButton(
                        enabled = state.subjects.isNotEmpty(),
                        onClick = {
                            gradeSubject = null
                            gradeOpen = true
                        },
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Známka")
                    }
                },
            )
        }
        item {
            SectionCard(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Text(
                    "Celkový průměr",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(86.dp)
                            .background(
                                MaterialTheme.colorScheme.primaryContainer,
                                expressiveShape(overall?.hashCode() ?: 5),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            Grades.formatAverage(overall),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                    Column {
                        Text(
                            "ze všech známek",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            "Hvězdička je jen pro radost, výpočet nemění.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (currentGrades.isEmpty() && state.grades.isNotEmpty()) {
                    Text(
                        "V tomto pololetí zatím nejsou známky. Starší pololetí zůstávají v archivu v Nastavení.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
        item {
            SectionCard {
                Text("Jak počítáme průměr?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    "Známka s vyšší vahou má větší vliv. Mínus (například 2−) znamená půl stupně navíc. Váha může být od 1 do 10.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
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
                        text = "Ke každému předmětu můžeš psát známky s váhou 1 až 10.",
                        actionLabel = "Přidat předmět",
                        onAction = {
                            subjectBeingEdited = null
                            subjectOpen = true
                        },
                    )
                }
            }
        } else {
            items(state.subjects, key = { it.id }) { subject ->
                val grades = currentGrades.filter { it.subjectId == subject.id }
                    .sortedByDescending { it.date }
                SubjectGradesCard(
                    subject = subject,
                    grades = grades,
                    onAddGrade = {
                        gradeSubject = subject.id
                        gradeOpen = true
                    },
                    onEditSubject = {
                        subjectBeingEdited = subject
                        subjectOpen = true
                    },
                    onDeleteSubject = { deleteSubject = subject },
                    onDeleteGrade = { deleteGrade = it },
                )
            }
        }
    }

    if (gradeOpen) {
        GradeDialog(
            exam = null,
            initialSubjectId = gradeSubject,
            defaultDate = ui.selectedDate,
            subjects = state.subjects,
            onDismiss = { gradeOpen = false },
            onSave = { grade ->
                viewModel.saveGrade(grade)
                gradeOpen = false
            },
        )
    }

    if (subjectOpen) {
        val deleteAction = subjectBeingEdited?.let { subject ->
            {
                deleteSubject = subject
                subjectOpen = false
            }
        }
        SubjectDialog(
            subject = subjectBeingEdited,
            onDismiss = { subjectOpen = false },
            onSave = {
                viewModel.saveSubject(it)
                subjectOpen = false
            },
            onDelete = deleteAction,
        )
    }

    deleteGrade?.let { grade ->
        ConfirmDialog(
            title = "Smazat známku?",
            text = "Známka ${grade.value}${if (grade.star) "*" else ""} bude odstraněna a průměr se přepočítá.",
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
        ConfirmDialog(
            title = "Smazat předmět?",
            text = "Předmět ${subject.name} bude smazán i s navázanými známkami, písemkami, domácími úkoly a hodinami v rozvrhu.",
            confirmLabel = "Smazat předmět",
            destructive = true,
            onConfirm = {
                viewModel.deleteSubject(subject)
                deleteSubject = null
            },
            onDismiss = { deleteSubject = null },
        )
    }
}

@Composable
private fun SubjectGradesCard(
    subject: Subject,
    grades: List<Grade>,
    onAddGrade: () -> Unit,
    onEditSubject: () -> Unit,
    onDeleteSubject: () -> Unit,
    onDeleteGrade: (Grade) -> Unit,
) {
    val average = Grades.weightedAverage(grades)
    var expanded by rememberSaveable(subject.id) { mutableStateOf(false) }
    val shownGrades = if (expanded || grades.size <= 3) grades else grades.take(3)
    Card(
        modifier = Modifier.fillMaxWidth().animateContentSize(),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SubjectMark(subject)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        subject.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        "${grades.size} ${Czech.grades(grades.size)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        Grades.formatAverage(average),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        if (average == null) "zatím bez průměru" else "vážený průměr",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (grades.isNotEmpty()) {
                HorizontalDivider(Modifier.padding(vertical = 10.dp))
                shownGrades.forEach { grade ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = grade.value + if (grade.star) "*" else "",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = grade.date.takeIf { it.isNotBlank() }
                                ?.let { ScheduleEngine.parseDate(it)?.let(ScheduleEngine::formattedDateShort) }
                                ?: "bez data",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        Tag("váha ${grade.weight}")
                        IconButton(onClick = { onDeleteGrade(grade) }) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Smazat známku",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
                if (grades.size > 3) {
                    TextButton(
                        onClick = { expanded = !expanded },
                        modifier = Modifier.padding(top = 2.dp),
                    ) {
                        Icon(
                            if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (expanded) "Sbalit známky" else "Zobrazit všechny (${grades.size})",
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                FilledTonalButton(onClick = onAddGrade) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Známka")
                }
                TextButton(onClick = onEditSubject) { Text("Upravit") }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onDeleteSubject) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Smazat předmět",
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}
