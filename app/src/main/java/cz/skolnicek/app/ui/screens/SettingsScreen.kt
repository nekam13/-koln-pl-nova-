@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package cz.skolnicek.app.ui.screens

import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoDelete
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BeachAccess
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import cz.skolnicek.app.BuildConfig
import cz.skolnicek.app.data.model.AttendanceEngine
import cz.skolnicek.app.data.model.AttendanceScope
import cz.skolnicek.app.data.model.CzechCalendar
import cz.skolnicek.app.data.model.Grades
import cz.skolnicek.app.data.model.Holiday
import cz.skolnicek.app.data.model.ScheduleEngine
import cz.skolnicek.app.data.model.SchoolPeriods
import cz.skolnicek.app.data.prefs.AccentChoice
import cz.skolnicek.app.data.prefs.ThemeMode
import cz.skolnicek.app.data.sync.SyncState
import cz.skolnicek.app.pdf.SchedulePdfExporter
import cz.skolnicek.app.ui.MainViewModel
import cz.skolnicek.app.ui.UiState
import cz.skolnicek.app.ui.components.CardTitle
import cz.skolnicek.app.ui.components.AttendanceSummaryBlock
import cz.skolnicek.app.ui.components.ConfirmDialog
import cz.skolnicek.app.ui.components.PageHeader
import cz.skolnicek.app.ui.components.SectionCard
import cz.skolnicek.app.ui.components.expressiveShape
import cz.skolnicek.app.ui.components.Tag
import cz.skolnicek.app.ui.components.tabular
import cz.skolnicek.app.ui.dialogs.DefaultScheduleDialog
import cz.skolnicek.app.ui.dialogs.HolidayDialog
import cz.skolnicek.app.ui.dialogs.NewSchoolYearDialog
import cz.skolnicek.app.ui.dialogs.PlannedAbsenceDialog
import cz.skolnicek.app.ui.dialogs.SchoolSettingsDialog
import cz.skolnicek.app.util.Czech
import java.time.LocalDate
import kotlinx.coroutines.launch

private enum class SettingsPage(val title: String, val subtitle: String) {
    OVERVIEW("Nastavení", "Vše důležité na jednom místě."),
    APPEARANCE("Vzhled a zvonění", "Motiv, akcent, zvuk zvonění a výchozí rozvrh."),
    ATTENDANCE("Docházka a prázdniny", "Sledování absence, kraj a turnus jarních prázdnin."),
    SYNC("Synchronizace a záloha", "SyncUp, párování a obnova dat."),
    SCHOOL("Školní rok a aplikace", "Pololetí, nový rok a průvodce."),
}

@Composable
fun SettingsScreen(ui: UiState, viewModel: MainViewModel) {
    val state = ui.state
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val notifications = state.settings.notifications
    var pageName by rememberSaveable { mutableStateOf(SettingsPage.OVERVIEW.name) }
    val page = SettingsPage.entries.firstOrNull { it.name == pageName } ?: SettingsPage.OVERVIEW
    BackHandler(enabled = page != SettingsPage.OVERVIEW) { pageName = SettingsPage.OVERVIEW.name }

    var holidayOpen by remember { mutableStateOf(false) }
    var schoolOpen by remember { mutableStateOf(false) }
    var defaultScheduleOpen by remember { mutableStateOf(false) }
    var clearDemoOpen by remember { mutableStateOf(false) }
    var resetAllOpen by remember { mutableStateOf(false) }
    var detachOpen by remember { mutableStateOf(false) }
    var holidayToDelete by remember { mutableStateOf<Holiday?>(null) }
    var pairingCode by remember { mutableStateOf<String?>(null) }
    var pendingPairCode by remember { mutableStateOf<String?>(null) }
    var pendingReceiveCode by remember { mutableStateOf<String?>(null) }
    var receiveOpen by remember { mutableStateOf(false) }
    var receiveCode by remember { mutableStateOf("") }
    var semesterSwitchTarget by remember { mutableStateOf<Int?>(null) }
    var newYearOpen by remember { mutableStateOf(false) }
    val attendance = state.settings.attendance
    var attendanceEnabled by remember(attendance) { mutableStateOf(attendance.enabled) }
    var attendanceScope by remember(attendance) { mutableStateOf(attendance.scope) }
    var attendanceThreshold by remember(attendance) { mutableStateOf(attendance.thresholdPercent.toString()) }
    var plannedAbsenceOpen by remember { mutableStateOf(false) }

    var notificationsEnabled by remember(notifications) { mutableStateOf(notifications.enabled) }
    var lead by remember(notifications) { mutableStateOf(notifications.lessonLead.toString()) }
    var reminderHour by remember(notifications) { mutableStateOf(notifications.testReminderHour.toString()) }

    val openSyncFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.attachSyncDocument(it) }
    }
    val openSyncFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        uri?.let { viewModel.attachSyncFolder(it) }
    }
    val createSyncFile = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        uri?.let { viewModel.attachSyncDocument(it) }
    }
    val createBackup = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        uri?.let { viewModel.exportBackup(it) }
    }
    val createSchedulePdf = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri ->
        uri?.let { viewModel.exportSchedulePdf(it, ui.weekStart) }
    }
    val openBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.importBackup(it) }
    }
    val openScheduleImport = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.importSchedule(it) }
    }
    val createPairing = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        val code = pendingPairCode
        if (uri != null && code != null) {
            viewModel.exportPairing(uri, code)
            pairingCode = code
        }
        pendingPairCode = null
    }
    val openPairing = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val code = pendingReceiveCode
        if (uri != null && code != null) viewModel.importPairing(uri, code)
        pendingReceiveCode = null
    }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
        modifier = Modifier.widthIn(max = 840.dp).fillMaxWidth().fillMaxHeight().testTag("settings-list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            if (page == SettingsPage.OVERVIEW) {
                PageHeader(
                    title = page.title,
                    eyebrow = "Podle tebe",
                    subtitle = "Tvá data zůstávají na tomto zařízení.",
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { pageName = SettingsPage.OVERVIEW.name }) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Zpět do nastavení",
                        )
                    }
                    Column(Modifier.padding(start = 4.dp)) {
                        Text(
                            page.title,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            page.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        if (page == SettingsPage.OVERVIEW) {
            item {
                SettingsOverview(
                    state = state,
                    themeLabel = ui.settings.themeMode.label,
                    syncLabel = ui.syncStatus.state.label,
                    notificationsEnabled = notifications.enabled,
                    attendanceEnabled = attendance.enabled,
                    onOpen = { pageName = it.name },
                    onToggleNotifications = {
                        viewModel.setNotifications(
                            it,
                            notifications.lessonLead,
                            notifications.testReminderHour,
                        )
                    },
                    onToggleAttendance = {
                        viewModel.saveAttendanceSettings(it, attendance.scope, attendance.thresholdPercent)
                    },
                )
            }
        }

        if (page == SettingsPage.SYNC) {
        item {
            SectionCard {
                CardTitle(
                    icon = Icons.Rounded.Sync,
                    title = "Synchronizace zařízení",
                    trailing = { SyncStatusChip(ui.syncStatus.state) },
                )
                Text(
                    "Bez cizího cloudu. Vyber JSON soubor ve složce, kterou spravuje SyncUp (Syncthing). " +
                        "Změny se do souboru zapisují automaticky a novější verze z jiného zařízení se načtou.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 8.dp),
                ) {
                    FilledTonalButton(onClick = { openSyncFolder.launch(null) }) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Vybrat složku")
                    }
                    FilledTonalButton(onClick = { openSyncFile.launch(arrayOf("*/*")) }) {
                        Text("Vybrat soubor")
                    }
                    FilledTonalButton(onClick = { createSyncFile.launch("skolnicek-sync.json") }) {
                        Text("Vytvořit soubor")
                    }
                    if (ui.settings.syncUri != null) {
                        Button(onClick = { viewModel.syncNow() }) {
                            Icon(Icons.Rounded.Sync, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Synchronizovat nyní")
                        }
                        FilledTonalButton(onClick = { detachOpen = true }) {
                            Text("Odpojit")
                        }
                    }
                }
                ui.syncStatus.fileName?.let { name ->
                    val last = if (ui.syncStatus.lastSyncAt > 0) {
                        " · naposledy ${Czech.timeAgo(ui.syncStatus.lastSyncAt)}"
                    } else {
                        ""
                    }
                    Text(
                        "Soubor: $name$last",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                ui.syncStatus.message?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (ui.syncStatus.state == SyncState.ERROR || ui.syncStatus.state == SyncState.CONFLICT) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                if (ui.syncStatus.state == SyncState.PENDING) {
                    LinearWavyProgressIndicator(
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                    Text(
                        "Zapisuji změny do souboru…",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                if (ui.syncStatus.state == SyncState.CONFLICT) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 8.dp),
                    ) {
                        Button(onClick = { viewModel.loadRemote() }) { Text("Načíst soubor") }
                        FilledTonalButton(onClick = { viewModel.keepLocal() }) { Text("Ponechat zařízení") }
                    }
                }
                HorizontalDivider(Modifier.padding(vertical = 12.dp))
                Text(
                    "Párování a jednorázový přenos",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    "Vygeneruj kód, přenes JSON soubor na druhé zařízení a tam data přijmi stejným kódem.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 8.dp),
                ) {
                    FilledTonalButton(onClick = {
                        val code = viewModel.newPairingCode()
                        pendingPairCode = code
                        createPairing.launch("skolnicek-parovani.json")
                    }) { Text("Vygenerovat párovací kód") }
                    FilledTonalButton(onClick = {
                        receiveCode = ""
                        receiveOpen = true
                    }) { Text("Přijmout data z kódu") }
                }
                Text(
                    "Ve správci souborů otevři složku SyncUp, ulož do ní soubor skolnicek-sync.json a na druhém zařízení vyber stejný soubor.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
        }

        }

        if (page == SettingsPage.APPEARANCE) {
        item {
            SectionCard {
                CardTitle(Icons.Rounded.NotificationsActive, "Upozornění")
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 6.dp),
                ) {
                    Switch(
                        checked = notificationsEnabled,
                        onCheckedChange = { notificationsEnabled = it },
                    )
                    Text("  Povolit upozornění", style = MaterialTheme.typography.bodyMedium)
                }
                Text(
                    "Upozornění plánuje systém, takže dorazí i když aplikace není otevřená. " +
                        "Před hodinou respektuje volno, suplování i odpadlé hodiny.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(top = 8.dp),
                ) {
                    OutlinedTextField(
                        value = lead,
                        onValueChange = { lead = it.filter(Char::isDigit).take(2) },
                        label = { Text("Před hodinou (min)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = reminderHour,
                        onValueChange = { reminderHour = it.filter(Char::isDigit).take(2) },
                        label = { Text("Písemka den předem (h)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 8.dp),
                ) {
                    Button(onClick = {
                        viewModel.setNotifications(
                            enabled = notificationsEnabled,
                            lead = lead.toIntOrNull() ?: 5,
                            hour = reminderHour.toIntOrNull() ?: 18,
                        )
                    }) { Text("Uložit upozornění") }
                    FilledTonalButton(onClick = { viewModel.testNotification() }) { Text("Vyzkoušet") }
                }
                Text(
                    "Písemka připomene dvakrát: o předcházejícím víkendu a znovu den předem.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }

        }

        if (page == SettingsPage.ATTENDANCE) {
        item {
            SectionCard {
                CardTitle(Icons.Rounded.Event, "Docházka a absence")
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 6.dp),
                ) {
                    Switch(checked = attendanceEnabled, onCheckedChange = { attendanceEnabled = it })
                    Text("  Sledovat absenci", style = MaterialTheme.typography.bodyMedium)
                }
                Text(
                    "Rychlé označení po hodině najdeš přímo v rozvrhu. Přehled a teplá mapa jsou u předmětů.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "Rozsah výpočtu",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AttendanceScope.entries.forEach { scope ->
                        FilterChip(
                            selected = attendanceScope == scope,
                            onClick = { attendanceScope = scope },
                            label = { Text(scope.label) },
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(top = 8.dp),
                ) {
                    OutlinedTextField(
                        value = attendanceThreshold,
                        onValueChange = { attendanceThreshold = it.filter(Char::isDigit).take(3) },
                        label = { Text("Práh absence (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Button(onClick = {
                        viewModel.saveAttendanceSettings(
                            enabled = attendanceEnabled,
                            scope = attendanceScope,
                            threshold = attendanceThreshold.toIntOrNull() ?: 20,
                        )
                    }) { Text("Uložit") }
                }
                if (attendance.enabled) {
                    AttendanceSummaryBlock(
                        AttendanceEngine.summary(state, null),
                        Modifier.padding(top = 10.dp),
                    )
                }
                FilledTonalButton(
                    onClick = { plannedAbsenceOpen = true },
                    modifier = Modifier.padding(top = 8.dp),
                ) {
                    Icon(Icons.Rounded.Event, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Naplánovat absenci")
                }
            }
        }

        }

        if (page == SettingsPage.ATTENDANCE) {
        item {
            SectionCard {
                CardTitle(
                    icon = Icons.Rounded.BeachAccess,
                    title = "Volno a prázdniny",
                    trailing = {
                        TextButton(onClick = { holidayOpen = true }) { Text("Přidat") }
                    },
                )
                Text(
                    "Přidej datum nebo rozsah dní bez výuky. Běžný rozvrh se tím nepřepíše.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "Oblast pro svátky a prázdniny",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 10.dp),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CzechCalendar.regions.forEach { region ->
                        FilterChip(
                            selected = state.settings.region == region.id,
                            onClick = { viewModel.applyCzechCalendar(region.id) },
                            label = { Text(region.label) },
                        )
                    }
                }
                if (state.settings.region.isNotBlank()) {
                    val selectedTurnus = state.settings.springTurnus.takeIf { it in 1..6 }
                        ?: CzechCalendar.defaultTurnus(state.settings.region)
                    Text(
                        "Turnus jarních prázdnin",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.testTag("spring-turnus"),
                    ) {
                        (1..6).forEach { turnus ->
                            FilterChip(
                                selected = selectedTurnus == turnus,
                                onClick = { viewModel.applyCzechCalendar(state.settings.region, turnus) },
                                label = { Text("$turnus.") },
                            )
                        }
                    }
                    val year = ScheduleEngine.parseDate(state.settings.schoolYearEnd)?.year
                    if (year != null) {
                        val (from, to) = CzechCalendar.springBreak(year, selectedTurnus)
                        Text(
                            "Turnus $selectedTurnus · ${ScheduleEngine.formattedDateShort(from)} – ${ScheduleEngine.formattedDateShort(to)}",
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("spring-turnus-range"),
                        )
                    }
                }
                Text(
                    "Svátky, podzimní, vánoční, pololetní, velikonoční i jarní prázdniny podle kraje se uloží offline. " +
                        "Každý den pak můžeš ručně upravit nebo doplnit.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
                if (state.settings.region.isNotBlank()) {
                    val regionLabel = CzechCalendar.regionLabel(state.settings.region).orEmpty()
                    FilledTonalButton(
                        onClick = { viewModel.applyCzechCalendar(state.settings.region) },
                        modifier = Modifier.padding(top = 6.dp),
                    ) {
                        Icon(Icons.Rounded.BeachAccess, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Aktualizovat pro $regionLabel")
                    }
                }
                if (state.holidays.isEmpty()) {
                    Text(
                        "Zatím nemáš zadané žádné volno.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                state.holidays.forEach { holiday ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Rounded.BeachAccess,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                            Text(holiday.name, style = MaterialTheme.typography.bodyMedium)
                            val from = ScheduleEngine.parseDate(holiday.from)?.let(ScheduleEngine::formattedDateShort) ?: holiday.from
                            val to = ScheduleEngine.parseDate(holiday.to)?.let(ScheduleEngine::formattedDateShort) ?: holiday.to
                            Text(
                                "$from – $to",
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (holiday.source == CzechCalendar.SOURCE) {
                                Tag("Z kalendáře oblasti")
                            }
                        }
                        IconButton(onClick = { holidayToDelete = holiday }) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Smazat volno",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        }

        }

        if (page == SettingsPage.SYNC) {
        item {
            SectionCard {
                CardTitle(Icons.Rounded.PictureAsPdf, "Rozvrh do PDF")
                Text(
                    "Ulož nebo sdílej celý týden pondělí–pátek jako přehlednou mřížku na šířku. Týden odpovídá aktuálně zvolenému dni v Rozvrhu.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 8.dp),
                ) {
                    Button(onClick = { createSchedulePdf.launch(SchedulePdfExporter.fileName(ui.weekStart)) }) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Uložit PDF")
                    }
                    FilledTonalButton(onClick = {
                        scope.launch {
                            val uri = viewModel.prepareSchedulePdf(ui.weekStart)
                            if (uri != null) {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = SchedulePdfExporter.MIME_TYPE
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                runCatching {
                                    context.startActivity(Intent.createChooser(intent, "Sdílet rozvrh"))
                                }.onFailure {
                                    Toast.makeText(context, "Sdílení PDF se nepodařilo otevřít.", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    }) {
                        Icon(Icons.Rounded.Share, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Sdílet PDF")
                    }
                }
                Text(
                    "PDF obsahuje časy hodin, předměty, učitele, místnosti, suplování i odpadlé hodiny a stručnou legendu.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
        }

        if (page == SettingsPage.SCHOOL) {
        item {
            SectionCard {
                CardTitle(Icons.Rounded.CalendarMonth, "Školní rok a pololetí")
                Text(
                    SchoolPeriods.label(state.settings),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    "Konec 1. pololetí: ${state.settings.semesterBreak.ifBlank { "nenastaveno" }} · konec roku: ${state.settings.schoolYearEnd.ifBlank { "nenastaveno" }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 8.dp),
                ) {
                    (1..2).forEach { semester ->
                        FilterChip(
                            selected = state.settings.semester == semester,
                            onClick = {
                                if (state.settings.semester != semester) semesterSwitchTarget = semester
                            },
                            label = { Text("${semester}. pololetí") },
                        )
                    }
                }
                Text(
                    "Přepnutím se známky a písemky aktuálního pololetí uloží do archivu a nové pololetí začne s čistým průměrem. Rozvrh, suplování, prázdniny a zvonění zůstanou beze změny.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
                val breakDate = ScheduleEngine.parseDate(state.settings.semesterBreak)
                if (state.settings.semester == 1 && breakDate != null && LocalDate.now().isAfter(breakDate)) {
                    Text(
                        "Přelom 1. pololetí už nastal. Přepni na 2. pololetí, až budeš chtít začít novou sadu známek.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                val yearEnd = ScheduleEngine.parseDate(state.settings.schoolYearEnd)
                if (yearEnd != null && LocalDate.now().isAfter(yearEnd)) {
                    Text(
                        "Konec školního roku už nastal. Tlačítkem níže zahájíš nový rok a staré známky zůstanou v archivu.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                val archived = state.grades
                    .groupBy { it.periodId.ifBlank { state.periodId } }
                    .filterKeys { it != state.periodId }
                    .toList()
                    .sortedByDescending { it.first }
                if (archived.isNotEmpty()) {
                    HorizontalDivider(Modifier.padding(vertical = 10.dp))
                    Text(
                        "Archiv známek",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    archived.forEach { (periodId, grades) ->
                        Text(
                            "${SchoolPeriods.periodLabel(periodId)} · ${grades.size} ${Czech.grades(grades.size)} · průměr ${Grades.formatAverage(Grades.weightedAverage(grades))}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
                Button(
                    onClick = { newYearOpen = true },
                    modifier = Modifier.padding(top = 10.dp),
                ) {
                    Text("Zahájit nový školní rok")
                }
            }
        }

        }

        if (page == SettingsPage.APPEARANCE) {
        item {
            SectionCard {
                CardTitle(
                    icon = Icons.Rounded.Schedule,
                    title = "Zvonění a školní rok",
                    trailing = {
                        TextButton(onClick = { schoolOpen = true }) { Text("Upravit") }
                    },
                )
                Text(
                    "Výchozí časy hodin včetně nulté, konec školního roku a přelom pololetí.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 8.dp),
                ) {
                    state.settings.bells.forEach { bell ->
                        Tag("H${bell.slot}: ${bell.start}–${bell.end}")
                    }
                }
                Text(
                    "Konec 1. pololetí: ${state.settings.semesterBreak.ifBlank { "nenastaveno" }}",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }

        }

        if (page == SettingsPage.APPEARANCE) {
        item {
            SectionCard {
                CardTitle(
                    icon = Icons.Rounded.CalendarMonth,
                    title = "Výchozí rozvrh",
                    trailing = {
                        TextButton(onClick = { defaultScheduleOpen = true }) { Text("Upravit") }
                    },
                )
                Text(
                    "Rozvrh pro všední dny od pondělí do pátku. Suplování a praktika ho nikdy nepřepíšou.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "${state.schedule.size} ${Czech.lessons(state.schedule.size)} v základním rozvrhu",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }

        }

        if (page == SettingsPage.APPEARANCE) {
        item {
            SectionCard {
                CardTitle(Icons.Rounded.Palette, "Vzhled")
                Text(
                    "Režim motivu",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = ui.settings.themeMode == mode,
                            onClick = { viewModel.setThemeMode(mode) },
                            label = { Text(mode.label) },
                        )
                    }
                }
                Text(
                    "Akcentová barva",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
                val manualAccentsEnabled =
                    Build.VERSION.SDK_INT < Build.VERSION_CODES.S || !ui.settings.dynamicColor
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AccentChoice.entries.forEach { accent ->
                        FilterChip(
                            selected = ui.settings.accent == accent,
                            enabled = accent == AccentChoice.DYNAMIC || manualAccentsEnabled,
                            onClick = { viewModel.setAccent(accent) },
                            label = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (accent.seed != null) {
                                        Box(
                                            Modifier
                                                .size(12.dp)
                                                .background(Color(accent.seed.toInt()), CircleShape),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                    }
                                    Text(accent.label)
                                }
                            },
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 4.dp),
                ) {
                    Switch(
                        checked = ui.settings.dynamicColor,
                        onCheckedChange = { viewModel.setDynamicColor(it) },
                        enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                    )
                    Text(
                        "  Dynamické barvy systému (Material You)",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Text(
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        "Výchozí volba. Na Androidu 12 a novějším aplikace převezme barvy z tapety. Vlastní akcent zapneš až po vypnutí tohoto přepínače."
                    } else {
                        "Dynamické barvy jsou dostupné od Androidu 12. Na starším systému se používá čistá výchozí M3 paleta nebo zvolený akcent."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        }

        if (page == SettingsPage.SYNC) {
        item {
            SectionCard {
                CardTitle(Icons.Rounded.Backup, "Záloha a vzorová data")
                Text(
                    "Exportuj čitelný JSON a ulož ho třeba do složky synchronizované přes SyncUp. Import rozvrhu zachová známky a písemky; obnovení celé zálohy nahradí všechna data.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 8.dp),
                ) {
                    Button(onClick = { createBackup.launch("skolnicek-backup.json") }) {
                        Text("Stáhnout zálohu")
                    }
                    FilledTonalButton(onClick = { openScheduleImport.launch(arrayOf("*/*")) }) {
                        Text("Importovat rozvrh")
                    }
                    FilledTonalButton(onClick = { openBackup.launch(arrayOf("*/*")) }) {
                        Text("Obnovit celou zálohu")
                    }
                }
                Text(
                    "Import rozvrhu sloučí předměty a hodiny z JSONu. Prázdné položky v souboru nic nesmažou a známky zůstanou.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
                HorizontalDivider(Modifier.padding(vertical = 12.dp))
                Text(
                    "Vzorová data",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    "Ukázkový rozvrh, známky, písemky a volno můžeš jedním krokem smazat a začít s čistým prostorem pro vlastní data.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 8.dp),
                ) {
                    if (ui.demoPresent) {
                        Button(onClick = { clearDemoOpen = true }) {
                            Icon(Icons.Rounded.AutoDelete, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Smazat vzor")
                        }
                    }
                    FilledTonalButton(onClick = { viewModel.seedDemo() }) {
                        Text("Načíst ukázková data")
                    }
                    TextButton(onClick = { resetAllOpen = true }) {
                        Text("Smazat vše", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        }

        if (page == SettingsPage.SCHOOL) {
        item {
            SectionCard {
                CardTitle(Icons.Rounded.Info, "O aplikaci")
                Text(
                    "Školníček · nativní aplikace pro Android",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    "Verze ${BuildConfig.VERSION_NAME} · offline-first, data zůstávají v zařízení.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "Rozvrh se suplováním, dvojhodinovky, známky s váhou, písemky navázané na hodiny a upozornění na pozadí. Bez reklam a bez účtu.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
                FilledTonalButton(
                    onClick = { viewModel.restartOnboarding() },
                    modifier = Modifier.padding(top = 10.dp),
                ) {
                    Icon(Icons.Rounded.School, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Spustit průvodce znovu")
                }
            }
        }
        }

    }

    }

    if (holidayOpen) {
        HolidayDialog(
            defaultDate = ui.selectedDate,
            onDismiss = { holidayOpen = false },
            onSave = {
                viewModel.addHoliday(it)
                holidayOpen = false
            },
        )
    }

    if (schoolOpen) {
        SchoolSettingsDialog(
            schoolYearEnd = state.settings.schoolYearEnd,
            semesterBreak = state.settings.semesterBreak,
            bells = state.settings.bells,
            onDismiss = { schoolOpen = false },
            onSave = { yearEnd, breakDate, bells ->
                viewModel.saveSchoolSettings(yearEnd, breakDate, bells)
                schoolOpen = false
            },
        )
    }

    if (newYearOpen) {
        NewSchoolYearDialog(
            currentYear = state.settings.schoolYear,
            nextYear = SchoolPeriods.schoolYearFor(SchoolPeriods.nextSchoolYearEnd(state.settings.schoolYearEnd)),
            onDismiss = { newYearOpen = false },
            onConfirm = { carrySubjects, carryBells, carrySchedule ->
                viewModel.startNewSchoolYear(carrySubjects, carryBells, carrySchedule)
                newYearOpen = false
            },
        )
    }

    semesterSwitchTarget?.let { target ->
        ConfirmDialog(
            title = "Přepnout na ${target}. pololetí?",
            text = "Známky a písemky aktuálního pololetí zůstanou v archivu. Nové pololetí začne s čistým průměrem. Rozvrh, suplování, prázdniny a zvonění zůstanou beze změny.",
            confirmLabel = "Přepnout pololetí",
            onConfirm = {
                viewModel.switchSemester(target)
                semesterSwitchTarget = null
            },
            onDismiss = { semesterSwitchTarget = null },
        )
    }

    if (plannedAbsenceOpen) {
        PlannedAbsenceDialog(
            state = state,
            defaultDate = ui.selectedDate,
            onDismiss = { plannedAbsenceOpen = false },
            onSave = { from, to, subjectId, slot, note ->
                viewModel.planAttendance(from, to, subjectId, slot, note)
                plannedAbsenceOpen = false
            },
        )
    }

    if (defaultScheduleOpen) {
        DefaultScheduleDialog(
            weekday = ui.selectedDate.dayOfWeek.value.coerceIn(1, 5),
            subjects = state.subjects,
            bells = state.settings.bells,
            lessons = state.schedule,
            state = state,
            onDismiss = { defaultScheduleOpen = false },
            onSave = { weekday, lessons ->
                viewModel.saveDefaultDay(weekday, lessons)
                defaultScheduleOpen = false
            },
        )
    }

    holidayToDelete?.let { holiday ->
        ConfirmDialog(
            title = "Smazat volno?",
            text = "${holiday.name} (${holiday.from} – ${holiday.to}) bude odstraněno a rozvrh se pro tyto dny vrátí k běžnému režimu.",
            confirmLabel = "Smazat",
            destructive = true,
            onConfirm = {
                viewModel.deleteHoliday(holiday)
                holidayToDelete = null
            },
            onDismiss = { holidayToDelete = null },
        )
    }

    if (detachOpen) {
        ConfirmDialog(
            title = "Odpojit synchronizaci?",
            text = "Soubor zůstane na místě, ale aplikace do něj přestane zapisovat. Data v zařízení zůstanou zachována.",
            confirmLabel = "Odpojit",
            onConfirm = {
                viewModel.disconnectSync()
                detachOpen = false
            },
            onDismiss = { detachOpen = false },
        )
    }

    if (clearDemoOpen) {
        ConfirmDialog(
            title = "Smazat vzorová data?",
            text = "Odstraní se ukázkové předměty, hodiny, známky, písemky, domácí úkoly, docházka, výsledné známky a volno. Tvoje vlastní data zůstanou.",
            confirmLabel = "Smazat vzor",
            destructive = true,
            extraLabel = "Smazat vše",
            onExtra = {
                viewModel.resetAll()
                clearDemoOpen = false
            },
            onConfirm = {
                viewModel.clearDemo()
                clearDemoOpen = false
            },
            onDismiss = { clearDemoOpen = false },
        )
    }

    if (resetAllOpen) {
        ConfirmDialog(
            title = "Smazat všechna data?",
            text = "Tato akce nevratně odstraní celý rozvrh, známky, písemky i nastavení. Zůstane jen prázdný Školníček.",
            confirmLabel = "Smazat vše",
            destructive = true,
            onConfirm = {
                viewModel.resetAll()
                resetAllOpen = false
            },
            onDismiss = { resetAllOpen = false },
        )
    }

    pairingCode?.let { code ->
        AlertDialog(
            onDismissRequest = { pairingCode = null },
            title = { Text("Párovací kód je připravený") },
            text = {
                Column {
                    Text(
                        "Soubor skolnicek-parovani.json se uložil. Přenes ho na druhé zařízení a tam zvol „Přijmout data z kódu“.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        code,
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { pairingCode = null }) { Text("Rozumím") }
            },
        )
    }

    if (receiveOpen) {
        AlertDialog(
            onDismissRequest = { receiveOpen = false },
            title = { Text("Přijmout data z kódu") },
            text = {
                Column {
                    Text(
                        "Zadej šestimístný kód z druhého zařízení a vyber jeho soubor skolnicek-parovani.json.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedTextField(
                        value = receiveCode,
                        onValueChange = { receiveCode = it.filter(Char::isDigit).take(6) },
                        label = { Text("Párovací kód") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = receiveCode.length == 6,
                    onClick = {
                        pendingReceiveCode = receiveCode
                        receiveOpen = false
                        openPairing.launch(arrayOf("*/*"))
                    },
                ) { Text("Vybrat soubor") }
            },
            dismissButton = {
                TextButton(onClick = { receiveOpen = false }) { Text("Zrušit") }
            },
        )
    }
}

@Composable
private fun SettingsOverview(
    state: cz.skolnicek.app.data.model.AppState,
    themeLabel: String,
    syncLabel: String,
    notificationsEnabled: Boolean,
    attendanceEnabled: Boolean,
    onOpen: (SettingsPage) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onToggleAttendance: (Boolean) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionCard(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
            CardTitle(Icons.Rounded.Tune, "Rychlé přepínače")
            QuickToggleRow(
                title = "Upozornění",
                subtitle = if (notificationsEnabled) "Zapnuto · připomínky hodin a písemek" else "Vypnuto",
                checked = notificationsEnabled,
                onCheckedChange = onToggleNotifications,
            )
            QuickToggleRow(
                title = "Sledování absence",
                subtitle = if (attendanceEnabled) "Zapnuto · počítá se z rozvrhu" else "Vypnuto",
                checked = attendanceEnabled,
                onCheckedChange = onToggleAttendance,
            )
        }
        SettingsNavCard(
            icon = Icons.Rounded.Palette,
            title = "Vzhled a zvonění",
            subtitle = "$themeLabel · ${state.settings.bells.size} hodin zvonění · výchozí rozvrh",
            onClick = { onOpen(SettingsPage.APPEARANCE) },
        )
        SettingsNavCard(
            icon = Icons.Rounded.Event,
            title = "Docházka a prázdniny",
            subtitle = if (state.settings.attendance.enabled) {
                "Zapnuto · ${CzechCalendar.regionLabel(state.settings.region) ?: "bez oblasti"}"
            } else {
                "Vypnuto · ${CzechCalendar.regionLabel(state.settings.region) ?: "vyber kraj"}"
            },
            onClick = { onOpen(SettingsPage.ATTENDANCE) },
        )
        SettingsNavCard(
            icon = Icons.Rounded.Sync,
            title = "Synchronizace a záloha",
            subtitle = "Lokální data · $syncLabel · JSON záloha",
            onClick = { onOpen(SettingsPage.SYNC) },
        )
        SettingsNavCard(
            icon = Icons.Rounded.CalendarMonth,
            title = "Školní rok a aplikace",
            subtitle = SchoolPeriods.label(state.settings),
            onClick = { onOpen(SettingsPage.SCHOOL) },
        )
    }
}

@Composable
private fun QuickToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsNavCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    SectionCard(modifier = Modifier.clickable(onClick = onClick)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(42.dp)
                    .background(MaterialTheme.colorScheme.secondaryContainer, expressiveShape(title.hashCode())),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(21.dp),
                )
            }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SyncStatusChip(state: SyncState) {
    val container = when (state) {
        SyncState.SYNCED -> MaterialTheme.colorScheme.primaryContainer
        SyncState.CONNECTED -> MaterialTheme.colorScheme.secondaryContainer
        SyncState.PENDING -> MaterialTheme.colorScheme.tertiaryContainer
        SyncState.CONFLICT, SyncState.ERROR -> MaterialTheme.colorScheme.errorContainer
        SyncState.LOCAL_ONLY -> MaterialTheme.colorScheme.surfaceVariant
    }
    val content = when (state) {
        SyncState.SYNCED -> MaterialTheme.colorScheme.onPrimaryContainer
        SyncState.CONNECTED -> MaterialTheme.colorScheme.onSecondaryContainer
        SyncState.PENDING -> MaterialTheme.colorScheme.onTertiaryContainer
        SyncState.CONFLICT, SyncState.ERROR -> MaterialTheme.colorScheme.onErrorContainer
        SyncState.LOCAL_ONLY -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Tag(text = state.label, container = container, content = content)
}
