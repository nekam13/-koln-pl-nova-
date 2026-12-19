@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package cz.skolnicek.app.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cz.skolnicek.app.data.model.Activity
import cz.skolnicek.app.data.model.ActivityIcon
import cz.skolnicek.app.data.model.AppState
import cz.skolnicek.app.data.model.Bell
import cz.skolnicek.app.data.model.DemoData
import cz.skolnicek.app.data.model.Exam
import cz.skolnicek.app.data.model.Grade
import cz.skolnicek.app.data.model.Grades
import cz.skolnicek.app.data.model.Holiday
import cz.skolnicek.app.data.model.Homework
import cz.skolnicek.app.data.model.Lesson
import cz.skolnicek.app.data.model.LessonChange
import cz.skolnicek.app.data.model.ResolvedLesson
import cz.skolnicek.app.data.model.ScheduleEngine
import cz.skolnicek.app.data.model.SuggestionEngine
import cz.skolnicek.app.data.model.Subject
import cz.skolnicek.app.data.model.SubjectColors
import cz.skolnicek.app.ui.components.DateField
import cz.skolnicek.app.ui.components.DragDropState
import cz.skolnicek.app.ui.components.DragHandle
import cz.skolnicek.app.ui.components.DragItem
import cz.skolnicek.app.ui.components.DragKind
import cz.skolnicek.app.ui.components.DropdownField
import cz.skolnicek.app.ui.components.SmartSuggestionField
import cz.skolnicek.app.ui.components.TimeField
import cz.skolnicek.app.ui.components.vector
import cz.skolnicek.app.ui.components.dropTarget
import java.time.LocalDate
import java.util.UUID
import kotlin.math.roundToInt
import cz.skolnicek.app.util.Czech

@Composable
fun LessonEditorSheet(
    lesson: ResolvedLesson?,
    date: LocalDate,
    subjects: List<Subject>,
    bells: List<Bell>,
    state: AppState,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (LessonChange) -> Unit,
    onReset: () -> Unit,
    onDelete: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var subjectId by remember { mutableStateOf(lesson?.subjectId ?: subjects.firstOrNull()?.id.orEmpty()) }
    var slot by remember { mutableStateOf(lesson?.slot ?: 1) }
    var start by remember { mutableStateOf(lesson?.start ?: bellFor(bells, 1)?.start ?: "08:00") }
    var end by remember { mutableStateOf(lesson?.end ?: bellFor(bells, 1)?.end ?: "08:45") }
    var teacher by remember { mutableStateOf(lesson?.teacher.orEmpty()) }
    var room by remember { mutableStateOf(lesson?.room.orEmpty()) }
    var note by remember { mutableStateOf(lesson?.note.orEmpty()) }
    var dropped by remember { mutableStateOf(lesson?.dropped ?: false) }
    val teacherSuggestions = remember(state, subjectId) { SuggestionEngine.teachers(state, subjectId) }
    val roomSuggestions = remember(state, subjectId) { SuggestionEngine.rooms(state, subjectId) }
    val valid = subjectId.isNotBlank() && start.isNotBlank() && end.isNotBlank() && start < end

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        scrimColor = BottomSheetDefaults.ScrimColor,
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                if (isNew) "Mimořádná hodina" else "Úprava hodiny · jen tento den",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                "${ScheduleEngine.formattedDate(date)} · výchozí rozvrh zůstane beze změny.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (lesson != null) {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (lesson.dropped) {
                                Text("Odpadá", style = MaterialTheme.typography.labelMedium)
                            } else if (lesson.note.isNotBlank()) {
                                Text("Praktikum / suplování", style = MaterialTheme.typography.labelMedium)
                            } else if (lesson.changed) {
                                Text("Suplování", style = MaterialTheme.typography.labelMedium)
                            } else {
                                Text("Pravidelná hodina", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        Text(
                            "${subjects.firstOrNull { it.id == lesson.subjectId }?.name ?: "Předmět"} · ${lesson.start}–${lesson.end}",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            "${lesson.room.ifBlank { "bez místnosti" }} · ${lesson.teacher.ifBlank { "učitel není zadán" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            DropdownField(
                label = "Předmět",
                selected = subjectId,
                options = subjects.map { it.id to "${it.name} (${it.abbr})" },
                onSelect = { subjectId = it },
            )
            DropdownField(
                label = "Hodina",
                selected = slot,
                options = (0..9).map { it to Czech.slotLabel(it) },
                onSelect = { newSlot ->
                    slot = newSlot
                    bellFor(bells, newSlot)?.let {
                        start = it.start
                        end = it.end
                    }
                },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TimeField("Začátek", start, { start = it }, Modifier.weight(1f))
                TimeField("Konec", end, { end = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SmartSuggestionField(
                    label = "Učitel",
                    value = teacher,
                    onValueChange = { teacher = it },
                    suggestions = teacherSuggestions,
                    modifier = Modifier.weight(1f),
                )
                SmartSuggestionField(
                    label = "Místnost",
                    value = room,
                    onValueChange = { room = it },
                    suggestions = roomSuggestions,
                    modifier = Modifier.weight(1f),
                )
            }
            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(200) },
                label = { Text("Poznámka (např. praktikum)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            if (!isNew) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = dropped, onCheckedChange = { dropped = it })
                    Text("  Tato hodina odpadá", style = MaterialTheme.typography.bodyMedium)
                }
            }
            if (!valid) {
                Text(
                    "Zkontroluj čas – začátek musí být před koncem.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Button(
                onClick = {
                    onSave(
                        LessonChange(
                            id = if (isNew) UUID.randomUUID().toString() else lesson?.id,
                            sourceId = if (isNew || lesson?.extra == true) null else lesson?.sourceId,
                            extra = isNew || lesson?.extra == true,
                            subjectId = subjectId,
                            slot = slot,
                            teacher = teacher.trim(),
                            room = room.trim(),
                            start = start,
                            end = end,
                            note = note.trim(),
                            dropped = dropped,
                        ),
                    )
                },
                enabled = valid,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (isNew) "Přidat hodinu" else "Uložit změnu")
            }
            if (!isNew && lesson != null) {
                if (lesson.extra) {
                    OutlinedButton(onClick = onDelete, modifier = Modifier.fillMaxWidth()) {
                        Text("Smazat mimořádnou hodinu")
                    }
                } else {
                    OutlinedButton(onClick = onReset, modifier = Modifier.fillMaxWidth()) {
                        Text("Vrátit výchozí stav")
                    }
                }
            }
        }
    }
}

@Composable
fun ExamDialog(
    exam: Exam?,
    defaultDate: LocalDate,
    subjects: List<Subject>,
    state: AppState? = null,
    onDismiss: () -> Unit,
    onSave: (Exam) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    var title by remember { mutableStateOf(exam?.title.orEmpty()) }
    var date by remember { mutableStateOf(exam?.date ?: defaultDate.toString()) }
    var subjectId by remember { mutableStateOf(exam?.subjectId ?: subjects.firstOrNull()?.id.orEmpty()) }
    var description by remember { mutableStateOf(exam?.description.orEmpty()) }
    var lessonId by remember { mutableStateOf(exam?.lessonId) }
    val parsedDate = ScheduleEngine.parseDate(date)
    val choices = remember(state, date, subjectId) {
        if (state == null) emptyList() else {
            parsedDate?.let { ScheduleEngine.lessonChoices(state, it, subjectId) }.orEmpty()
        }
    }
    LaunchedEffect(date, subjectId, choices) {
        if (state != null && (lessonId == null || choices.none { it.lessonId == lessonId })) {
            lessonId = choices.firstOrNull()?.lessonId
        }
    }
    val valid = title.isNotBlank() && subjectId.isNotBlank() && date.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (exam == null) "Nová písemka" else "Upravit písemku") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(100) },
                    label = { Text("Název písemky") },
                    placeholder = { Text("Například Čtvrtletní práce") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                DateField("Datum", date, { date = it })
                DropdownField(
                    label = "Předmět",
                    selected = subjectId,
                    options = subjects.map { it.id to "${it.name} (${it.abbr})" },
                    onSelect = { subjectId = it },
                )
                if (state != null && choices.isNotEmpty()) {
                    DropdownField(
                        label = "Hodina, ve které se píše",
                        selected = lessonId,
                        options = choices.map { it.lessonId to it.label },
                        onSelect = { lessonId = it },
                    )
                    if (choices.size > 1) {
                        Text(
                            "Předmět má v tento den více hodin. Vyber konkrétní hodinu, aby bylo jasné, kdy se píše.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                } else if (state != null) {
                    Text(
                        "Předmět v tento den nemá hodinu. Písemka zůstane bez vazby na rozvrh.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(1000) },
                    label = { Text("Popis nebo poznámka") },
                    placeholder = { Text("Co si zopakovat?") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = valid,
                onClick = {
                    onSave(
                        Exam(
                            id = exam?.id ?: UUID.randomUUID().toString(),
                            title = title.trim(),
                            description = description.trim(),
                            subjectId = subjectId,
                            date = date,
                            lessonId = lessonId,
                            gradeId = exam?.gradeId,
                            periodId = exam?.periodId.orEmpty(),
                        ),
                    )
                },
            ) { Text(if (exam == null) "Naplánovat" else "Uložit změny") }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text("Smazat", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) { Text("Zrušit") }
            }
        },
    )
}

@Composable
fun HomeworkDialog(
    homework: Homework?,
    defaultDate: LocalDate,
    subjects: List<Subject>,
    state: AppState,
    onDismiss: () -> Unit,
    onSave: (Homework) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    var title by remember { mutableStateOf(homework?.title.orEmpty()) }
    var date by remember { mutableStateOf(homework?.date ?: defaultDate.toString()) }
    var subjectId by remember { mutableStateOf(homework?.subjectId ?: subjects.firstOrNull()?.id.orEmpty()) }
    var description by remember { mutableStateOf(homework?.description.orEmpty()) }
    var done by remember { mutableStateOf(homework?.done ?: false) }
    var lessonId by remember { mutableStateOf(homework?.lessonId) }
    val parsedDate = ScheduleEngine.parseDate(date)
    val choices = remember(state, date, subjectId) {
        parsedDate?.let { ScheduleEngine.lessonChoices(state, it, subjectId) }.orEmpty()
    }
    LaunchedEffect(date, subjectId, choices) {
        if (lessonId == null || choices.none { it.lessonId == lessonId }) {
            lessonId = choices.firstOrNull()?.lessonId
        }
    }
    val valid = title.isNotBlank() && subjectId.isNotBlank() && date.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (homework == null) "Nový domácí úkol" else "Upravit domácí úkol") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(100) },
                    label = { Text("Název úkolu") },
                    placeholder = { Text("Například Pracovní list 12") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                DateField("Termín", date, { date = it })
                DropdownField(
                    label = "Předmět",
                    selected = subjectId,
                    options = subjects.map { it.id to "${it.name} (${it.abbr})" },
                    onSelect = { subjectId = it },
                )
                if (choices.isNotEmpty()) {
                    DropdownField(
                        label = "Hodina, ke které se úkol váže",
                        selected = lessonId,
                        options = choices.map { it.lessonId to it.label },
                        onSelect = { lessonId = it },
                    )
                    if (choices.size > 1) {
                        Text(
                            "Předmět má v tento den více hodin. Vyber konkrétní hodinu, aby bylo jasné, kdy úkol odevzdat.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                } else {
                    Text(
                        "Předmět v tento den nemá hodinu. Úkol uložíme bez vazby na rozvrh.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(1000) },
                    label = { Text("Popis úkolu") },
                    placeholder = { Text("Co je potřeba udělat?") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = done, onCheckedChange = { done = it })
                    Text("  Úkol je splněný", style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = valid,
                onClick = {
                    onSave(
                        Homework(
                            id = homework?.id ?: UUID.randomUUID().toString(),
                            title = title.trim(),
                            description = description.trim(),
                            subjectId = subjectId,
                            date = date,
                            lessonId = lessonId,
                            done = done,
                            periodId = homework?.periodId.orEmpty(),
                        ),
                    )
                },
            ) { Text(if (homework == null) "Přidat úkol" else "Uložit změny") }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text("Smazat", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) { Text("Zrušit") }
            }
        },
    )
}

@Composable
fun GradeDialog(
    exam: Exam?,
    initialSubjectId: String?,
    defaultDate: LocalDate,
    subjects: List<Subject>,
    onDismiss: () -> Unit,
    onSave: (Grade) -> Unit,
    grade: Grade? = null,
    onDelete: (() -> Unit)? = null,
) {
    var subjectId by remember {
        mutableStateOf(
            grade?.subjectId ?: exam?.subjectId ?: initialSubjectId ?: subjects.firstOrNull()?.id.orEmpty(),
        )
    }
    var value by remember { mutableStateOf(grade?.value ?: "1") }
    var weight by remember { mutableStateOf((grade?.weight ?: 1).toFloat()) }
    var star by remember { mutableStateOf(grade?.star ?: false) }
    var date by remember { mutableStateOf(grade?.date ?: exam?.date ?: defaultDate.toString()) }
    var note by remember { mutableStateOf(grade?.note.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                when {
                    exam != null -> "Výsledek písemky"
                    grade != null -> "Upravit známku"
                    else -> "Přidat známku"
                },
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (exam != null) {
                    Text(
                        "${exam.title} · známka se zapíše k předmětu a písemka se uzavře.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                DropdownField(
                    label = "Předmět",
                    selected = subjectId,
                    options = subjects.map { it.id to "${it.name} (${it.abbr})" },
                    onSelect = { subjectId = it },
                )
                Text("Známka", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Grades.values.forEach { option ->
                        FilterChip(
                            selected = value == option,
                            onClick = { value = option },
                            label = { Text(option) },
                        )
                    }
                }
                Text("Váha ${weight.roundToInt()} (1–10)", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = weight,
                    onValueChange = { weight = it },
                    valueRange = 1f..10f,
                    steps = 8,
                )
                DateField("Datum", date, { date = it })
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = star, onCheckedChange = { star = it })
                    Text("  Přidat hvězdičku *", style = MaterialTheme.typography.bodyMedium)
                }
                Text(
                    "Hvězdička je jen pro radost, výpočet průměru nemění.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(200) },
                    label = { Text("Poznámka") },
                    placeholder = { Text("Například ústní zkoušení, projekt…") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = subjectId.isNotBlank(),
                onClick = {
                    onSave(
                        Grade(
                            id = grade?.id ?: UUID.randomUUID().toString(),
                            subjectId = subjectId,
                            value = value,
                            weight = weight.roundToInt(),
                            star = star,
                            date = date,
                            periodId = grade?.periodId.orEmpty(),
                            note = note.trim(),
                        ),
                    )
                },
            ) {
                Text(
                    when {
                        exam != null -> "Uzavřít písemku"
                        grade != null -> "Uložit změny"
                        else -> "Přidat známku"
                    },
                )
            }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text("Smazat", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) { Text("Zrušit") }
            }
        },
    )
}

@Composable
fun ActivityDialog(
    activity: Activity?,
    defaultDate: LocalDate,
    onDismiss: () -> Unit,
    onSave: (Activity) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(activity?.name.orEmpty()) }
    var weekly by remember { mutableStateOf(activity?.date.isNullOrBlank()) }
    var weekday by remember { mutableStateOf(activity?.weekday ?: defaultDate.dayOfWeek.value) }
    var date by remember { mutableStateOf(activity?.date?.takeIf { it.isNotBlank() } ?: defaultDate.toString()) }
    var start by remember { mutableStateOf(activity?.start ?: "16:00") }
    var end by remember { mutableStateOf(activity?.end ?: "17:00") }
    var place by remember { mutableStateOf(activity?.place.orEmpty()) }
    var note by remember { mutableStateOf(activity?.note.orEmpty()) }
    var color by remember { mutableStateOf(activity?.color ?: 210) }
    var icon by remember { mutableStateOf(activity?.icon ?: ActivityIcon.SPORT) }
    val valid = name.isNotBlank() && start.isNotBlank() && end.isNotBlank() && start < end &&
        (weekly || ScheduleEngine.parseDate(date) != null)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        scrimColor = BottomSheetDefaults.ScrimColor,
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                if (activity == null) "Nová mimoškolní aktivita" else "Úprava aktivity",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                "Kroužky, ZUŠ, tréninky a další aktivity se zobrazí v rozvrhu dne. Do docházky do školy se nepočítají.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(60) },
                label = { Text("Název aktivity") },
                placeholder = { Text("Fotbal, ZUŠ – klavír, kroužek robotiky…") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = weekly, onCheckedChange = { weekly = it })
                Text("  Opakovat každý týden", style = MaterialTheme.typography.bodyMedium)
            }
            if (weekly) {
                Text("Den", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..7).forEach { day ->
                        FilterChip(
                            selected = weekday == day,
                            onClick = { weekday = day },
                            label = { Text(ScheduleEngine.shortDay(day)) },
                        )
                    }
                }
            } else {
                DateField("Datum", date, { date = it })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TimeField("Začátek", start, { start = it }, Modifier.weight(1f))
                TimeField("Konec", end, { end = it }, Modifier.weight(1f))
            }
            OutlinedTextField(
                value = place,
                onValueChange = { place = it.take(60) },
                label = { Text("Místo (volitelné)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(120) },
                label = { Text("Poznámka (volitelné)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Text("Ikona", style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ActivityIcon.entries.forEach { option ->
                    FilterChip(
                        selected = icon == option,
                        onClick = { icon = option },
                        label = { Text(option.label) },
                        leadingIcon = {
                            Icon(option.vector(), contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                    )
                }
            }
            Text("Barva", style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                activityColors.forEach { (hue, label) ->
                    FilterChip(
                        selected = color == hue,
                        onClick = { color = hue },
                        label = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier
                                        .size(12.dp)
                                        .background(Color(SubjectColors.hsl(hue, 0.55, 0.45)), CircleShape),
                                )
                                Spacer(Modifier.size(6.dp))
                                Text(label)
                            }
                        },
                    )
                }
            }
            if (!valid) {
                Text(
                    "Zkontroluj název a čas – začátek musí být před koncem.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Button(
                onClick = {
                    onSave(
                        Activity(
                            id = activity?.id ?: UUID.randomUUID().toString(),
                            name = name.trim(),
                            weekday = weekday.coerceIn(1, 7),
                            start = start,
                            end = end,
                            place = place.trim(),
                            note = note.trim(),
                            color = color,
                            icon = icon,
                            date = if (weekly) "" else date,
                        ),
                    )
                },
                enabled = valid,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (activity == null) "Přidat aktivitu" else "Uložit aktivitu")
            }
            if (onDelete != null) {
                OutlinedButton(onClick = onDelete, modifier = Modifier.fillMaxWidth()) {
                    Text("Smazat aktivitu", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

private val activityColors = listOf(
    210 to "Modrá",
    150 to "Zelená",
    30 to "Oranžová",
    280 to "Fialová",
    340 to "Růžová",
    100 to "Olivová",
    0 to "Červená",
    250 to "Indigo",
)

@Composable
fun SubjectDialog(
    subject: Subject?,
    onDismiss: () -> Unit,
    onSave: (Subject) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    var name by remember { mutableStateOf(subject?.name.orEmpty()) }
    var abbr by remember { mutableStateOf(subject?.abbr.orEmpty()) }
    val valid = name.isNotBlank() && abbr.isNotBlank()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (subject == null) "Nový předmět" else "Upravit předmět") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(60) },
                    label = { Text("Název") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = abbr,
                    onValueChange = { abbr = it.take(8) },
                    label = { Text("Zkratka") },
                    singleLine = true,
                )
                Text(
                    "Barva předmětu se počítá z celého názvu, takže je vždy stejná.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = valid,
                onClick = {
                    onSave(
                        Subject(
                            id = subject?.id ?: UUID.randomUUID().toString(),
                            name = name.trim(),
                            abbr = abbr.trim(),
                        ),
                    )
                },
            ) { Text("Uložit") }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text("Smazat", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) { Text("Zrušit") }
            }
        },
    )
}

@Composable
fun HolidayDialog(
    defaultDate: LocalDate,
    onDismiss: () -> Unit,
    onSave: (Holiday) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var from by remember { mutableStateOf(defaultDate.toString()) }
    var to by remember { mutableStateOf(defaultDate.toString()) }
    val valid = name.isNotBlank() && from.isNotBlank() && to.isNotBlank() && from <= to
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Přidat volno nebo prázdniny") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(80) },
                    label = { Text("Název") },
                    placeholder = { Text("Jarní prázdniny") },
                    singleLine = true,
                )
                DateField("Od", from, { from = it })
                DateField("Do", to, { to = it })
                if (from > to) {
                    Text(
                        "Datum „od“ nemůže být po datu „do“.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = valid,
                onClick = { onSave(Holiday(name.trim(), from, to)) },
            ) { Text("Přidat volno") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Zrušit") } },
    )
}

@Composable
fun SchoolSettingsDialog(
    schoolYearEnd: String,
    semesterBreak: String,
    bells: List<Bell>,
    onDismiss: () -> Unit,
    onSave: (String, String, List<Bell>) -> Unit,
) {
    var yearEnd by remember { mutableStateOf(schoolYearEnd) }
    var breakDate by remember { mutableStateOf(semesterBreak) }
    val rows = remember {
        mutableStateListOf<Bell>().apply {
            for (slot in 0..9) {
                add(bells.firstOrNull { it.slot == slot } ?: DemoData.defaultBells()[slot])
            }
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Zvonění, školní rok a pololetí") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                DateField("Konec školního roku", yearEnd, { yearEnd = it })
                DateField("Konec 1. pololetí", breakDate, { breakDate = it })
                Text(
                    "Časy jednotlivých hodin včetně nulté. Použijí se jako výchozí při úpravě rozvrhu.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                rows.forEachIndexed { index, bell ->
                    HorizontalDivider()
                    Text(Czech.slotLabel(index), style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TimeField(
                            "Začátek",
                            bell.start,
                            { rows[index] = rows[index].copy(start = it) },
                            Modifier.weight(1f),
                        )
                        TimeField(
                            "Konec",
                            bell.end,
                            { rows[index] = rows[index].copy(end = it) },
                            Modifier.weight(1f),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = ScheduleEngine.parseDate(yearEnd) != null,
                onClick = {
                    onSave(
                        yearEnd,
                        breakDate,
                        rows.mapIndexedNotNull { index, bell ->
                            if (bell.start.isNotBlank() && bell.end.isNotBlank() && bell.start < bell.end) {
                                Bell(index, bell.start, bell.end)
                            } else {
                                null
                            }
                        },
                    )
                },
            ) { Text("Uložit nastavení") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Zrušit") } },
    )
}

@Composable
fun NewSchoolYearDialog(
    currentYear: String,
    nextYear: String,
    onDismiss: () -> Unit,
    onConfirm: (carrySubjects: Boolean, carryBells: Boolean, carrySchedule: Boolean) -> Unit,
) {
    var carrySubjects by remember { mutableStateOf(true) }
    var carryBells by remember { mutableStateOf(true) }
    var carrySchedule by remember { mutableStateOf(true) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Zahájit nový školní rok") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Školní rok $currentYear se uzavře a začne $nextYear.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    "Známky a písemky zůstanou v archivu. Nový rok začne 1. pololetím s čistým průměrem. Prázdniny a suplování se vyčistí, protože patří k předchozímu roku.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                CheckRow("Přenést předměty", carrySubjects) {
                    carrySubjects = it
                    if (!it) carrySchedule = false
                }
                CheckRow("Přenést zvonění", carryBells) { carryBells = it }
                CheckRow("Přenést výchozí rozvrh", carrySchedule && carrySubjects, enabled = carrySubjects) {
                    carrySchedule = it
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(carrySubjects, carryBells, carrySchedule && carrySubjects) }) {
                Text("Zahájit nový rok")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Zrušit") } },
    )
}

@Composable
private fun CheckRow(label: String, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = onChange, enabled = enabled)
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

private data class DefaultRow(
    val id: String?,
    val subjectId: String,
    val start: String,
    val end: String,
    val teacher: String,
    val room: String,
)

@Composable
fun DefaultScheduleDialog(
    weekday: Int,
    subjects: List<Subject>,
    bells: List<Bell>,
    lessons: List<Lesson>,
    state: AppState,
    onDismiss: () -> Unit,
    onSave: (Int, List<Lesson>) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedWeekday by remember { mutableStateOf(weekday) }
    val rows = remember {
        mutableStateListOf<DefaultRow>().apply {
            addAll(buildRows(selectedWeekday, lessons, bells))
        }
    }
    val dragState = remember { DragDropState() }
    var error by remember { mutableStateOf<String?>(null) }
    dragState.onDrop = { item, target ->
        if (item.kind == DragKind.SLOT && target.startsWith("slot:")) {
            val from = item.key.removePrefix("slot:").toIntOrNull()
            val to = target.removePrefix("slot:").toIntOrNull()
            if (from != null && to != null && from != to && from in rows.indices && to in rows.indices) {
                val moved = rows[from]
                rows[from] = rows[to]
                rows[to] = moved
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        scrimColor = BottomSheetDefaults.ScrimColor,
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                "Výchozí rozvrh",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                "Předmět i údaje hodiny přetáhni za úchyt na jinou hodinu. Suplování výchozí rozvrh nikdy nepřepíše.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            DropdownField(
                label = "Den v týdnu",
                selected = selectedWeekday,
                options = (1..5).map { it to ScheduleEngine.fullDay(it) },
                onSelect = { day ->
                    selectedWeekday = day
                    rows.clear()
                    rows.addAll(buildRows(day, lessons, bells))
                },
            )
            rows.forEachIndexed { index, row ->
                val slot = index
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .dropTarget(dragState, "slot:$slot"),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                ) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                Czech.slotLabel(slot),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
                            )
                            DragHandle(
                                state = dragState,
                                item = DragItem(DragKind.SLOT, "slot:$slot", Czech.slotLabel(slot)),
                            )
                        }
                        DropdownField(
                            label = "Předmět",
                            selected = row.subjectId,
                            options = listOf("" to "Bez hodiny") + subjects.map { it.id to "${it.name} (${it.abbr})" },
                            onSelect = { rows[index] = rows[index].copy(subjectId = it) },
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TimeField(
                                "Od",
                                row.start,
                                { rows[index] = rows[index].copy(start = it) },
                                Modifier.weight(1f),
                            )
                            TimeField(
                                "Do",
                                row.end,
                                { rows[index] = rows[index].copy(end = it) },
                                Modifier.weight(1f),
                            )
                        }
                        val teacherSuggestions = remember(state, row.subjectId) {
                            SuggestionEngine.teachers(state, row.subjectId)
                        }
                        val roomSuggestions = remember(state, row.subjectId) {
                            SuggestionEngine.rooms(state, row.subjectId)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SmartSuggestionField(
                                label = "Učitel",
                                value = row.teacher,
                                onValueChange = { rows[index] = rows[index].copy(teacher = it) },
                                suggestions = teacherSuggestions,
                                modifier = Modifier.weight(1f),
                            )
                            SmartSuggestionField(
                                label = "Místnost",
                                value = row.room,
                                onValueChange = { rows[index] = rows[index].copy(room = it) },
                                suggestions = roomSuggestions,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
            error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Button(
                onClick = {
                    val invalid = rows.withIndex().firstOrNull { (_, row) ->
                        row.subjectId.isNotBlank() &&
                            (row.start.isBlank() || row.end.isBlank() || row.start >= row.end)
                    }
                    if (invalid != null) {
                        error = "Zkontroluj čas: ${Czech.slotLabel(invalid.index)}."
                        return@Button
                    }
                    val result = rows.mapIndexedNotNull { index, row ->
                        if (row.subjectId.isBlank()) {
                            null
                        } else {
                            Lesson(
                                id = row.id ?: UUID.randomUUID().toString(),
                                weekday = selectedWeekday,
                                slot = index,
                                subjectId = row.subjectId,
                                teacher = row.teacher.trim(),
                                room = row.room.trim(),
                                start = row.start,
                                end = row.end,
                            )
                        }
                    }
                    onSave(selectedWeekday, result)
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Uložit výchozí rozvrh") }
            Spacer(Modifier.height(8.dp))
        }
    }
}

private fun buildRows(weekday: Int, lessons: List<Lesson>, bells: List<Bell>): List<DefaultRow> =
    (0..9).map { slot ->
        val lesson = lessons.firstOrNull { it.weekday == weekday && it.slot == slot }
        val bell = bellFor(bells, slot)
        DefaultRow(
            id = lesson?.id,
            subjectId = lesson?.subjectId.orEmpty(),
            start = lesson?.start ?: bell?.start ?: "%02d:00".format(7 + slot),
            end = lesson?.end ?: bell?.end ?: "%02d:45".format(7 + slot),
            teacher = lesson?.teacher.orEmpty(),
            room = lesson?.room.orEmpty(),
        )
    }

private fun bellFor(bells: List<Bell>, slot: Int): Bell? = bells.firstOrNull { it.slot == slot }



@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun WhatIfDialog(
    subjectName: String,
    onDismiss: () -> Unit,
    onAdd: (cz.skolnicek.app.data.model.SimulatedGrade) -> Unit,
) {
    var value by remember { mutableStateOf("1") }
    var weight by remember { mutableStateOf(1f) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Zkušební známka") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "$subjectName · simulace se neuloží do skutečného průměru.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text("Známka", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Grades.values.forEach { option ->
                        FilterChip(
                            selected = value == option,
                            onClick = { value = option },
                            label = { Text(option) },
                        )
                    }
                }
                Text("Váha ${weight.roundToInt()} (1–10)", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = weight,
                    onValueChange = { weight = it },
                    valueRange = 1f..10f,
                    steps = 8,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onAdd(cz.skolnicek.app.data.model.SimulatedGrade(value, weight.roundToInt())) }) {
                Text("Přidat do simulace")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Zrušit") } },
    )
}
