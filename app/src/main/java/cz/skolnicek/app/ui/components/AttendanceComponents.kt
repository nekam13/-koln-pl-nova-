package cz.skolnicek.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import cz.skolnicek.app.data.model.AppState
import cz.skolnicek.app.data.model.AttendanceDay
import cz.skolnicek.app.data.model.AttendanceDayStatus
import cz.skolnicek.app.data.model.AttendanceEngine
import cz.skolnicek.app.data.model.AttendanceRecord
import cz.skolnicek.app.data.model.AttendanceStatus
import cz.skolnicek.app.data.model.AttendanceSummary
import cz.skolnicek.app.data.model.ScheduleEngine
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AttendanceSummaryBlock(
    summary: AttendanceSummary,
    modifier: Modifier = Modifier,
    showThreshold: Boolean = true,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            AttendanceMetric("Odučeno", summary.totalLessons.toString(), Modifier.weight(1f))
            AttendanceMetric("Absence", summary.missed.toString(), Modifier.weight(1f))
            AttendanceMetric("Procenta", String.format(java.util.Locale.forLanguageTag("cs-CZ"), "%.1f %%", summary.percent), Modifier.weight(1f))
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Tag("Pozdní ${summary.late}")
            Tag("Brzký ${summary.early}")
            if (summary.planned > 0) Tag("Plánováno ${summary.planned}")
        }
        if (showThreshold && summary.overThreshold) {
            Text(
                "Absence překročila zvolený práh ${summary.thresholdPercent} %.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun AttendanceMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium.tabular(), fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AttendanceHeatmap(
    state: AppState,
    subjectId: String? = null,
    today: LocalDate = LocalDate.now(),
    modifier: Modifier = Modifier,
) {
    val days = remember(state.currentAttendance, state.schedule, state.exceptions, state.holidays, subjectId, today) {
        AttendanceEngine.lastDays(state, subjectId, today, 30)
    }
    var selected by remember { mutableStateOf<AttendanceDay?>(null) }

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "Posledních 30 dní",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        days.chunked(6).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                row.forEach { day ->
                    HeatmapCell(day = day, onClick = { selected = day })
                }
            }
        }
        AttendanceLegend()
        selected?.let { day ->
            Text(
                "${ScheduleEngine.formattedDate(day.date)} · ${day.status.label}" +
                    if (day.lessons > 0) " · ${day.lessons} h" else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun HeatmapCell(day: AttendanceDay, onClick: () -> Unit) {
    val (container, content, icon) = when (day.status) {
        AttendanceDayStatus.OK -> Triple(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer, Icons.Rounded.Check)
        AttendanceDayStatus.ABSENT -> Triple(MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer, Icons.Rounded.EventBusy)
        AttendanceDayStatus.DEVIATION -> Triple(MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer, Icons.Rounded.Schedule)
        AttendanceDayStatus.PLANNED -> Triple(MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer, Icons.Rounded.Event)
        AttendanceDayStatus.NO_SCHOOL -> Triple(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant, Icons.Rounded.Remove)
    }
    Surface(
        modifier = Modifier
            .size(42.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = container,
        contentColor = content,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(3.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = day.status.label, modifier = Modifier.size(13.dp))
            Text(
                day.date.dayOfMonth.toString(),
                style = MaterialTheme.typography.labelSmall.tabular(),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AttendanceLegend() {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        LegendItem(Icons.Rounded.Check, "Bez absence")
        LegendItem(Icons.Rounded.Schedule, "Pozdní / brzký")
        LegendItem(Icons.Rounded.EventBusy, "Absence")
        LegendItem(Icons.Rounded.Event, "Plánovaná")
        LegendItem(Icons.Rounded.Remove, "Bez výuky")
    }
}

@Composable
private fun LegendItem(icon: ImageVector, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(3.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AttendanceQuickRow(
    record: AttendanceRecord?,
    onSelect: (AttendanceStatus?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember(record?.id, record?.status, record?.planned) { mutableStateOf(false) }

    Column(modifier.fillMaxWidth().padding(start = 60.dp, end = 8.dp, top = 2.dp)) {
        if (record?.planned == true) {
            Tag(
                "Plánovaná absence" + if (record.note.isNotBlank()) " · ${record.note}" else "",
                container = MaterialTheme.colorScheme.secondaryContainer,
                content = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Spacer(Modifier.size(4.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            AssistChip(
                onClick = { expanded = !expanded },
                label = {
                    Text(
                        record?.status?.shortLabel() ?: "Docházka",
                        style = MaterialTheme.typography.labelSmall,
                    )
                },
                leadingIcon = {
                    Icon(
                        record?.status?.icon() ?: Icons.Rounded.EventBusy,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                },
            )
            if (record != null) {
                IconButton(onClick = { onSelect(null) }, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Zrušit záznam docházky",
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
        if (expanded) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                AttendanceStatus.entries.forEach { status ->
                    FilterChip(
                        selected = record != null && record.status == status && !record.planned,
                        onClick = {
                            val current = record
                            onSelect(if (current != null && current.status == status && !current.planned) null else status)
                            expanded = false
                        },
                        label = {
                            Text(
                                when (status) {
                                    AttendanceStatus.LATE -> "Pozdní"
                                    AttendanceStatus.ABSENT -> "Absence"
                                    AttendanceStatus.EARLY -> "Brzký"
                                },
                                style = MaterialTheme.typography.labelSmall,
                            )
                        },
                        leadingIcon = {
                            Icon(status.icon(), contentDescription = null, modifier = Modifier.size(14.dp))
                        },
                    )
                }
            }
        }
    }
}

private fun AttendanceStatus.shortLabel(): String = when (this) {
    AttendanceStatus.LATE -> "Pozdní"
    AttendanceStatus.ABSENT -> "Absence"
    AttendanceStatus.EARLY -> "Brzký"
}

private fun AttendanceStatus.icon(): ImageVector = when (this) {
    AttendanceStatus.LATE -> Icons.Rounded.Schedule
    AttendanceStatus.ABSENT -> Icons.Rounded.EventBusy
    AttendanceStatus.EARLY -> Icons.AutoMirrored.Rounded.ExitToApp
}
