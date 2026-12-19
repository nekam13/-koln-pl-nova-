package cz.skolnicek.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cz.skolnicek.app.data.model.AppState
import cz.skolnicek.app.data.model.AttendanceEngine
import cz.skolnicek.app.data.model.AttendanceRecord
import cz.skolnicek.app.data.model.AttendanceStatus
import cz.skolnicek.app.data.model.Grade
import cz.skolnicek.app.data.model.Grades
import cz.skolnicek.app.data.model.SchoolPeriods
import cz.skolnicek.app.data.model.SimulatedGrade
import cz.skolnicek.app.data.model.Subject
import cz.skolnicek.app.ui.components.AttendanceHeatmap
import cz.skolnicek.app.ui.components.DailyQuoteFooter
import cz.skolnicek.app.ui.components.AttendanceSummaryBlock
import cz.skolnicek.app.ui.components.DropdownField
import cz.skolnicek.app.ui.components.EmptyState
import cz.skolnicek.app.ui.components.SectionCard
import cz.skolnicek.app.ui.components.SectionTitle
import cz.skolnicek.app.ui.components.SubjectMark
import cz.skolnicek.app.ui.components.Tag
import cz.skolnicek.app.ui.components.tabular
import cz.skolnicek.app.ui.dialogs.WhatIfDialog
import cz.skolnicek.app.util.Czech

@Composable
internal fun SubjectDetail(
    state: AppState,
    subject: Subject,
    compact: Boolean,
    onBack: () -> Unit,
    onEditSubject: () -> Unit,
    onDeleteSubject: () -> Unit,
    onAddGrade: () -> Unit,
    onEditGrade: (Grade) -> Unit,
    onDeleteGrade: (Grade) -> Unit,
    onSaveSimulated: (List<SimulatedGrade>) -> Unit,
    onSaveReport: (Int, String) -> Unit,
    onDeleteReport: (Int) -> Unit,
    onEditAttendance: (AttendanceRecord) -> Unit,
    onPlanAttendance: () -> Unit,
) {
    val grades = state.currentGrades.filter { it.subjectId == subject.id }.sortedByDescending { it.date }
    val average = remember(grades) { Grades.weightedAverage(grades) }
    val simulated = remember(subject.id) { mutableStateListOf<SimulatedGrade>() }
    val simulatedAverage = Grades.simulatedAverage(grades, simulated)
    val summary = remember(state.currentAttendance, state.schedule, subject.id, state.settings.attendance) {
        if (state.settings.attendance.enabled) AttendanceEngine.summary(state, subject.id) else null
    }
    val records = state.currentAttendance
        .filter { it.subjectId == subject.id }
        .sortedByDescending { it.date }
    var whatIfOpen by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("subject-detail"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (compact) {
            item {
                TextButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Zpět na předměty")
                }
            }
        }
        item {
            SectionCard(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SubjectMark(subject, large = true)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(subject.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${grades.size} ${Czech.grades(grades.size)} · ${subject.abbr}",
                            style = MaterialTheme.typography.bodySmall.tabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            Grades.formatAverage(average),
                            style = MaterialTheme.typography.headlineMedium.tabular(),
                            fontWeight = FontWeight.Bold,
                        )
                        Text("vážený průměr", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 10.dp)) {
                    FilledTonalButton(onClick = onAddGrade) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Známka")
                    }
                    TextButton(onClick = onEditSubject) {
                        Icon(Icons.Rounded.Edit, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Upravit")
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = onDeleteSubject) {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = "Smazat předmět",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
        item {
            SectionTitle("Známky", if (grades.isEmpty()) null else "${grades.size} ${Czech.grades(grades.size)}")
        }
        if (grades.isEmpty()) {
            item {
                SectionCard {
                    EmptyState(
                        icon = Icons.Rounded.School,
                        title = "Zatím žádná známka",
                        text = "Přidej známku s váhou 1 až 10. Průměr se přepočítá okamžitě.",
                        actionLabel = "Přidat známku",
                        onAction = onAddGrade,
                    )
                }
            }
        } else {
            items(grades, key = { it.id }) { grade ->
                GradeRow(grade = grade, onEdit = { onEditGrade(grade) })
            }
        }
        item {
            SectionCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Insights, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Předvídač známek", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
                Text(
                    "Zkus, co by se stalo s průměrem. Zkušební známky se neuloží, dokud je výslovně nepřevedeš na skutečné.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(top = 10.dp),
                ) {
                    Text(
                        Grades.formatAverage(average),
                        style = MaterialTheme.typography.headlineSmall.tabular(),
                        fontWeight = FontWeight.Bold,
                    )
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Simulovaný průměr")
                    Text(
                        Grades.formatAverage(simulatedAverage),
                        style = MaterialTheme.typography.headlineSmall.tabular(),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    val diff = if (average != null && simulatedAverage != null) simulatedAverage - average else null
                    if (diff != null && kotlin.math.abs(diff) >= 0.005) {
                        Tag(
                            if (diff > 0) "+${Grades.formatAverage(diff)}" else Grades.formatAverage(diff),
                            container = if (diff > 0) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                            content = if (diff > 0) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
                if (simulated.isNotEmpty()) {
                    Column(Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        simulated.forEachIndexed { index, sim ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Tag(
                                    "Zkušební ${sim.value}",
                                    container = MaterialTheme.colorScheme.tertiaryContainer,
                                    content = MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("váha ${sim.weight}", style = MaterialTheme.typography.labelSmall.tabular())
                                Spacer(Modifier.weight(1f))
                                IconButton(onClick = { simulated.removeAt(index) }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Odebrat zkušební známku")
                                }
                            }
                        }
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 6.dp),
                ) {
                    FilledTonalButton(onClick = { whatIfOpen = true }) { Text("Přidat zkušební známku") }
                    TextButton(onClick = { simulated.clear() }, enabled = simulated.isNotEmpty()) { Text("Resetovat") }
                }
                if (simulated.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            onSaveSimulated(simulated.toList())
                            simulated.clear()
                        },
                    ) { Text("Uložit jako skutečnou známku") }
                }
            }
        }
        item {
            SectionCard {
                Text("Vysvědčení", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    "Výsledná známka za pololetí je jen evidence. Průběžný vážený průměr neovlivní.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
                (1..2).forEach { semester ->
                    val existing = state.currentReportGrades.firstOrNull {
                        it.subjectId == subject.id && it.semester == semester
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                        Text(
                            SchoolPeriods.semesterLabel(semester),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        DropdownField(
                            label = "Známka",
                            selected = existing?.value.orEmpty(),
                            options = listOf("" to "—") + Grades.values.map { it to it },
                            onSelect = { value ->
                                if (value.isBlank()) {
                                    if (existing != null) onDeleteReport(semester)
                                } else {
                                    onSaveReport(semester, value)
                                }
                            },
                            modifier = Modifier.width(150.dp),
                        )
                    }
                }
            }
        }
        if (summary != null) {
            item {
                SectionCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Event, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Absence předmětu", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    }
                    AttendanceSummaryBlock(summary, Modifier.padding(top = 8.dp))
                    AttendanceHeatmap(state, subject.id, modifier = Modifier.padding(top = 10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                        FilledTonalButton(onClick = onPlanAttendance) {
                            Icon(Icons.Rounded.Event, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Naplánovat absenci")
                        }
                    }
                }
            }
            item {
                SectionTitle("Záznamy docházky", if (records.isEmpty()) null else "${records.size}")
            }
            if (records.isEmpty()) {
                item {
                    Text(
                        "Zatím žádné záznamy. Po skončení hodiny ji můžeš označit přímo v rozvrhu.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                items(records, key = { it.id }) { record ->
                    AttendanceRecordRow(record = record, onEdit = { onEditAttendance(record) })
                }
            }
        }
        item { DailyQuoteFooter(state) }
    }

    if (whatIfOpen) {
        WhatIfDialog(
            subjectName = subject.name,
            onDismiss = { whatIfOpen = false },
            onAdd = {
                simulated += it
                whatIfOpen = false
            },
        )
    }
}

@Composable
private fun GradeRow(grade: Grade, onEdit: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(modifier = Modifier.width(48.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    grade.value,
                    style = MaterialTheme.typography.titleLarge.tabular(),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (grade.star) {
                    Icon(
                        Icons.Rounded.Star,
                        contentDescription = "Oblíbená známka",
                        modifier = Modifier.padding(start = 2.dp).size(14.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    grade.date.takeIf { it.isNotBlank() }
                        ?.let { cz.skolnicek.app.data.model.ScheduleEngine.parseDate(it) }
                        ?.let { cz.skolnicek.app.data.model.ScheduleEngine.formattedDateShort(it) }
                        ?: "bez data",
                    style = MaterialTheme.typography.bodySmall.tabular(),
                )
                if (grade.note.isNotBlank()) {
                    Text(
                        grade.note,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Tag("váha ${grade.weight}")
            IconButton(onClick = onEdit) {
                Icon(Icons.Rounded.Edit, contentDescription = "Upravit známku")
            }
        }
    }
}

@Composable
private fun AttendanceRecordRow(record: AttendanceRecord, onEdit: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        cz.skolnicek.app.data.model.ScheduleEngine.parseDate(record.date)
                            ?.let { cz.skolnicek.app.data.model.ScheduleEngine.formattedDateShort(it) }
                            ?: record.date,
                        style = MaterialTheme.typography.bodyMedium.tabular(),
                    )
                    Tag(
                        record.status.label,
                        container = if (record.status == AttendanceStatus.ABSENT) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.tertiaryContainer
                        },
                        content = if (record.status == AttendanceStatus.ABSENT) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onTertiaryContainer
                        },
                    )
                    if (record.planned) Tag("Plánovaná")
                }
                if (record.note.isNotBlank()) {
                    Text(
                        record.note,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Rounded.Edit, contentDescription = "Upravit záznam docházky")
            }
        }
    }
}

@Composable
internal fun EmptyDetail(onAddSubject: (() -> Unit)? = null) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        EmptyState(
            icon = Icons.AutoMirrored.Rounded.MenuBook,
            title = if (onAddSubject == null) "Vyber předmět" else "Zatím žádný předmět",
            text = "Vlevo je seznam předmětů. Klepnutím otevřeš známky, předvídač a absenci.",
            actionLabel = if (onAddSubject == null) null else "Přidat první předmět",
            onAction = onAddSubject,
        )
    }
}
