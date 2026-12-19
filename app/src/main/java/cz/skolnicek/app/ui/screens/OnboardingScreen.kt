@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package cz.skolnicek.app.ui.screens

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import cz.skolnicek.app.data.model.AttendanceScope
import cz.skolnicek.app.data.model.CzechCalendar
import cz.skolnicek.app.data.model.SchoolPeriods
import cz.skolnicek.app.data.prefs.AccentChoice
import cz.skolnicek.app.data.prefs.ThemeMode
import cz.skolnicek.app.ui.MainViewModel
import cz.skolnicek.app.ui.UiState
import cz.skolnicek.app.ui.components.ConfirmDialog
import cz.skolnicek.app.ui.components.MaxWidthContent
import cz.skolnicek.app.ui.components.tabular
import cz.skolnicek.app.ui.dialogs.SchoolSettingsDialog

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OnboardingScreen(ui: UiState, viewModel: MainViewModel) {
    val state = ui.state
    var step by rememberSaveable { mutableIntStateOf(0) }
    var resetOpen by remember { mutableStateOf(false) }
    var schoolOpen by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(viewModel::importBackup)
    }
    val attendance = state.settings.attendance
    var attendanceEnabled by remember(attendance.enabled) { mutableStateOf(attendance.enabled) }
    var attendanceScope by remember(attendance.scope) { mutableStateOf(attendance.scope) }
    var attendanceThreshold by remember(attendance.thresholdPercent) {
        mutableStateOf(attendance.thresholdPercent.toString())
    }
    fun finish() {
        viewModel.saveAttendanceSettings(
            enabled = attendanceEnabled,
            scope = attendanceScope,
            threshold = attendanceThreshold.toIntOrNull() ?: attendance.thresholdPercent,
        )
        viewModel.completeOnboarding()
    }
    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbar.showSnackbar(it) }
    }
    BackHandler(enabled = step > 0) { step-- }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { padding ->
            MaxWidthContent(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 24.dp, vertical = 12.dp),
            ) {
                Column(Modifier.fillMaxSize()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Školníček",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = { finish() }) {
                            Text("Přeskočit")
                        }
                    }
                    StepDots(step)
                    Text(
                        text = when (step) {
                            0 -> "Krok 1 ze 3 · Vzhled"
                            1 -> "Krok 2 ze 3 · Zvonění, rozvrh a oblast"
                            else -> "Krok 3 ze 3 · Sledování absence"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                    AnimatedContent(
                    targetState = step,
                    modifier = Modifier.weight(1f),
                    transitionSpec = {
                        val forward = targetState >= initialState
                        val enter = slideInHorizontally(tween(260)) { if (forward) it / 3 else -it / 3 } + fadeIn(tween(200))
                        val exit = slideOutHorizontally(tween(200)) { if (forward) -it / 4 else it / 4 } + fadeOut(tween(160))
                        enter togetherWith exit
                    },
                    label = "onboarding-step",
                ) { current ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.Top,
                    ) {
                        when (current) {
                            0 -> AppearanceStep(ui, viewModel)
                            1 -> SchoolStep(
                                ui = ui,
                                viewModel = viewModel,
                                onEditBells = { schoolOpen = true },
                                onImport = { importLauncher.launch(arrayOf("*/*")) },
                                onReset = { resetOpen = true },
                            )
                            else -> AttendanceStep(
                                enabled = attendanceEnabled,
                                scope = attendanceScope,
                                threshold = attendanceThreshold,
                                onEnabledChange = { attendanceEnabled = it },
                                onScopeChange = { attendanceScope = it },
                                onThresholdChange = { attendanceThreshold = it },
                                summary = summaryText(ui, attendanceEnabled, attendanceScope, attendanceThreshold),
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (step > 0) {
                        TextButton(onClick = { step-- }) { Text("Zpět") }
                    }
                    Spacer(Modifier.weight(1f))
                    Button(
                        onClick = {
                            if (step < 2) step++ else finish()
                        },
                    ) {
                        Text(if (step < 2) "Pokračovat" else "Hotovo")
                    }
                }
            }
        }
    }

    }
    if (resetOpen) {
        ConfirmDialog(
            title = "Začít s čistým rozvrhem?",
            text = "Odstraní se vzorová i všechna ostatní data. Zůstane jen prázdný rozvrh a výchozí zvonění.",
            confirmLabel = "Začít čistě",
            destructive = true,
            onConfirm = {
                viewModel.resetAll()
                resetOpen = false
            },
            onDismiss = { resetOpen = false },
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
}

@Composable
private fun StepDots(step: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp)
            .semantics(mergeDescendants = true) { contentDescription = "Krok ${step + 1} ze 3" },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(3) { index ->
            Box(
                Modifier
                    .padding(horizontal = 4.dp)
                    .size(if (index == step) 10.dp else 8.dp)
                    .background(
                        if (index == step) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        CircleShape,
                    ),
            )
        }
    }
}

private fun summaryText(
    ui: UiState,
    enabled: Boolean,
    scope: AttendanceScope,
    threshold: String,
): String {
    if (!enabled) return "Sledování absence zůstane vypnuté. Můžeš ho zapnout kdykoli v Nastavení."
    val value = threshold.toIntOrNull()?.coerceIn(0, 100) ?: ui.state.settings.attendance.thresholdPercent
    return "${scope.label} · upozornění nad $value %. Vše se počítá z reálného rozvrhu."
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AppearanceStep(ui: UiState, viewModel: MainViewModel) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(32.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.tertiaryContainer,
                    ),
                ),
            ),
    ) {
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .offset(x = 28.dp, y = (-30).dp)
                .size(112.dp)
                .background(
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.20f),
                    MaterialShapes.Cookie12Sided.toShape(),
                ),
        )
        Column(Modifier.padding(20.dp)) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .background(MaterialTheme.colorScheme.primary, MaterialShapes.Cookie4Sided.toShape()),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.School,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(44.dp),
                )
            }
            Spacer(Modifier.height(16.dp))
            Text("Vítej ve Školníčku", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(
                "Nejdřív si sladíme vzhled. Rozvrh, známky, písemky i docházka pak budou vypadat přesně podle tebe.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
    OnboardingCard {
        Text("Krok 1 · Vzhled", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Text(
            "Vyber světlý, tmavý nebo systémový režim. Na Androidu 12+ se barvy převezmou z tapety.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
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
        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(
                checked = ui.settings.dynamicColor,
                onCheckedChange = { viewModel.setDynamicColor(it) },
                enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
            )
            Text("  Dynamické barvy Material You", style = MaterialTheme.typography.bodyMedium)
        }
        val manualAccents = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || !ui.settings.dynamicColor
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AccentChoice.entries.forEach { accent ->
                FilterChip(
                    selected = ui.settings.accent == accent,
                    enabled = accent == AccentChoice.DYNAMIC || manualAccents,
                    onClick = { viewModel.setAccent(accent) },
                    label = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            accent.seed?.let { seed ->
                                Box(
                                    Modifier
                                        .size(12.dp)
                                        .background(androidx.compose.ui.graphics.Color(seed.toInt()), CircleShape),
                                )
                                Spacer(Modifier.width(6.dp))
                            }
                            Text(accent.label)
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun SchoolStep(
    ui: UiState,
    viewModel: MainViewModel,
    onEditBells: () -> Unit,
    onImport: () -> Unit,
    onReset: () -> Unit,
) {
    val settings = ui.state.settings
    Text("Krok 2 · Zvonění, rozvrh a oblast", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
    Text(
        "Nastav časy hodin včetně nulté H0, vyber vzorový rozvrh a urči kraj, ze kterého se načtou svátky a prázdniny.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 6.dp),
    )
    OnboardingCard {
        Text("Zvonění", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Text(
            SchoolPeriods.label(settings),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        settings.bells.sortedBy { it.slot }.take(5).forEach { bell ->
            Text(
                "H${bell.slot} · ${bell.start}–${bell.end}",
                style = MaterialTheme.typography.bodySmall.tabular(),
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        Text(
            "… a další hodiny. Každá hodina nebo praktikum může mít vlastní čas.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
        FilledTonalButton(onClick = onEditBells, modifier = Modifier.padding(top = 8.dp)) {
            Text("Upravit školní rok a zvonění")
        }
        FilledTonalButton(
            onClick = { viewModel.requestNotificationPermission?.invoke() },
            modifier = Modifier.padding(top = 6.dp),
        ) {
            Icon(Icons.Rounded.NotificationsActive, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Povolit upozornění")
        }
    }
    OnboardingCard {
        Text("Základní rozvrh", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Text(
            "Můžeš začít se vzorovým rozvrhem, naimportovat JSON zálohu, nebo začít úplně čistě.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(onClick = { viewModel.seedDemo() }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Icon(Icons.Rounded.School, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Načíst vzorová data")
        }
        FilledTonalButton(onClick = onImport, modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
            Icon(Icons.Rounded.Backup, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Importovat JSON zálohu")
        }
        OutlinedButton(onClick = onReset, modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Začít s čistým rozvrhem")
        }
        if (ui.demoPresent) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(6.dp))
                Text("Vzorová data jsou připravená k prohlédnutí.", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    OnboardingCard {
        Text("Oblast v ČR", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Text(
            "Vyber kraj. Aplikace předvyplní státní svátky a školní prázdniny včetně jarních prázdnin podle turnusu. " +
                "Data se uloží offline a každý den můžeš ručně upravit.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CzechCalendar.regions.forEach { region ->
                FilterChip(
                    selected = settings.region == region.id,
                    onClick = { viewModel.applyCzechCalendar(region.id) },
                    label = { Text(region.label) },
                )
            }
        }
        if (settings.region.isNotBlank()) {
            val selectedTurnus = settings.springTurnus.takeIf { it in 1..6 }
                ?: CzechCalendar.defaultTurnus(settings.region)
            Text(
                "Turnus jarních prázdnin",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (1..6).forEach { turnus ->
                    FilterChip(
                        selected = selectedTurnus == turnus,
                        onClick = { viewModel.applyCzechCalendar(settings.region, turnus) },
                        label = { Text("$turnus.") },
                    )
                }
            }
            Text(
                "Načteno pro ${CzechCalendar.regionLabel(settings.region)}, turnus $selectedTurnus. Termíny můžeš kdykoli změnit v Nastavení.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun AttendanceStep(
    enabled: Boolean,
    scope: AttendanceScope,
    threshold: String,
    onEnabledChange: (Boolean) -> Unit,
    onScopeChange: (AttendanceScope) -> Unit,
    onThresholdChange: (String) -> Unit,
    summary: String,
) {
    Text("Krok 3 · Sledování absence", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
    Text(
        "Volitelné. Když sledování zapneš, aplikace bude počítat odučené hodiny, absence i pozdní příchody přímo z rozvrhu.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 6.dp),
    )
    OnboardingCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.EventBusy, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text("Sledovat absenci", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    "Vypnuté sledování nezmění rozvrh ani známky.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = enabled, onCheckedChange = onEnabledChange)
        }
        if (enabled) {
            Text("Období", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AttendanceScope.entries.forEach { option ->
                    FilterChip(
                        selected = scope == option,
                        onClick = { onScopeChange(option) },
                        label = { Text(option.label) },
                    )
                }
            }
            OutlinedTextField(
                value = threshold,
                onValueChange = { onThresholdChange(it.filter(Char::isDigit).take(3)) },
                label = { Text("Práh absence v %") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
            Text(
                "Práh slouží jen k upozornění. Do průměru známek absence nevstupuje.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        Text(
            summary,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
    OnboardingCard {
        Text("Připraveno", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Text(
            "Průvodce můžeš kdykoli spustit znovu v Nastavení → O aplikaci. Všechna data zůstávají v tomto zařízení.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
private fun OnboardingCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp), content = content)
    }
}
