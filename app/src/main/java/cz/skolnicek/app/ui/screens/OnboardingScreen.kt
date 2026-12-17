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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cz.skolnicek.app.data.model.SchoolPeriods
import cz.skolnicek.app.data.prefs.AccentChoice
import cz.skolnicek.app.data.prefs.ThemeMode
import cz.skolnicek.app.ui.MainViewModel
import cz.skolnicek.app.ui.UiState
import cz.skolnicek.app.ui.components.ConfirmDialog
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
    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbar.showSnackbar(it) }
    }
    BackHandler(enabled = step > 0) { step-- }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { padding ->
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 24.dp, vertical = 12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Školníček",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { viewModel.completeOnboarding() }) {
                        Text("Přeskočit")
                    }
                }
                StepDots(step)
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
                        verticalArrangement = Arrangement.Center,
                    ) {
                        when (current) {
                            0 -> WelcomeStep(ui, viewModel)
                            1 -> StartStep(ui, viewModel, onImport = { importLauncher.launch(arrayOf("*/*")) }, onReset = { resetOpen = true })
                            else -> SchoolYearStep(ui, viewModel, onEdit = { schoolOpen = true })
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
                            if (step < 2) step++ else viewModel.completeOnboarding()
                        },
                    ) {
                        Text(if (step < 2) "Pokračovat" else "Hotovo")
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
        modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun WelcomeStep(ui: UiState, viewModel: MainViewModel) {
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
                "Rozvrh, suplování, písemky, známky, domácí úkoly i docházka na jednom místě. Všechno funguje offline a data zůstávají v tvém zařízení.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
    Spacer(Modifier.height(14.dp))
    OnboardingCard {
        Text("Vzhled", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Text(
            "Vyber si světlý, tmavý nebo systémový režim. Na Androidu 12+ se barvy převezmou z tapety.",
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
    OnboardingCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Text("Upozornění", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        }
        Text(
            "Připomeneme hodinu podle tvého předstihu a písemku dvakrát: o víkendu a den předem. Dorazí i při zavřené aplikaci.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
        FilledTonalButton(
            onClick = { viewModel.requestNotificationPermission?.invoke() },
            modifier = Modifier.padding(top = 8.dp),
        ) {
            Icon(Icons.Rounded.NotificationsActive, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Povolit upozornění")
        }
        Text(
            "Na Androidu 13 a novějším se oprávnění zobrazí jako systémový dialog. Kdykoli ho můžeš změnit v Nastavení.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
private fun StartStep(
    ui: UiState,
    viewModel: MainViewModel,
    onImport: () -> Unit,
    onReset: () -> Unit,
) {
    Text("Začni podle sebe", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
    Text(
        "Můžeš si nejdřív prohlédnout vzorový rozvrh, naimportovat zálohu z jiného zařízení, nebo začít úplně čistě.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 6.dp),
    )
    OnboardingCard {
        Button(onClick = { viewModel.seedDemo() }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Rounded.School, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Načíst vzorová data")
        }
        FilledTonalButton(onClick = onImport, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Icon(Icons.Rounded.Backup, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Importovat JSON zálohu")
        }
        OutlinedButton(onClick = onReset, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Začít s čistým rozvrhem")
        }
        if (ui.demoPresent) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 10.dp),
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(6.dp))
                Text("Vzorová data jsou připravená k prohlédnutí.", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    OnboardingCard {
        Text("Synchronizace se SyncUpem", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Text(
            "Po dokončení průvodce otevři Nastavení → Synchronizace zařízení a vyber JSON soubor ve složce SyncUp. " +
                "Změny se pak zapisují automaticky a novější verze z jiného zařízení se načtou.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
private fun SchoolYearStep(ui: UiState, viewModel: MainViewModel, onEdit: () -> Unit) {
    val settings = ui.state.settings
    Text("Školní rok a zvonění", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
    Text(
        "Zkontroluj školní rok, pololetí a časy zvonění. Nultá hodina H0 je dostupná stejně jako ostatní hodiny.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 6.dp),
    )
    OnboardingCard {
        Text(SchoolPeriods.label(settings), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(
            "Konec školního roku: ${settings.schoolYearEnd} · konec 1. pololetí: ${settings.semesterBreak}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
        Text(
            "Pololetí",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 10.dp),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(1, 2).forEach { semester ->
                FilterChip(
                    selected = settings.semester == semester,
                    onClick = { viewModel.switchSemester(semester) },
                    label = { Text("$semester. pololetí") },
                )
            }
        }
        FilledTonalButton(onClick = onEdit, modifier = Modifier.padding(top = 10.dp)) {
            Text("Upravit školní rok a zvonění")
        }
    }
    OnboardingCard {
        Text("Zvonění", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        settings.bells.sortedBy { it.slot }.take(4).forEach { bell ->
            Text(
                "H${bell.slot} · ${bell.start}–${bell.end}",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        Text(
            "… a další hodiny v Nastavení. Každá hodina nebo praktikum může mít vlastní čas.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
private fun OnboardingCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp), content = content)
    }
}
