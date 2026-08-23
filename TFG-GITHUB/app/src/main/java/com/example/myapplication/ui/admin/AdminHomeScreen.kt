package com.example.myapplication.ui.admin

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapplication.R
import com.example.myapplication.data.AdminUserDetail
import com.example.myapplication.data.GameTypes
import com.example.myapplication.data.UserEntity
import com.example.myapplication.ui.components.AccuracyRing
import com.example.myapplication.ui.components.AnimalCardPad
import com.example.myapplication.ui.components.ScreenScaffold
import com.example.myapplication.ui.components.SectionLabel
import com.example.myapplication.ui.components.SimonPad
import com.example.myapplication.ui.components.SimonTopBar
import com.example.myapplication.ui.components.SimonTherapyReport
import com.example.myapplication.ui.components.SimpleBarChart
import com.example.myapplication.ui.components.SoftCard
import com.example.myapplication.ui.components.StaggeredEnter
import com.example.myapplication.ui.theme.Fog
import com.example.myapplication.ui.theme.FogMuted
import com.example.myapplication.ui.theme.GlowTeal
import com.example.myapplication.ui.theme.Night
import com.example.myapplication.ui.theme.NightElevated
import com.example.myapplication.ui.theme.SimonRed
import com.example.myapplication.ui.util.GameFormatters
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminHomeScreen(
    viewModel: AdminViewModel,
    onOpenUser: (Int) -> Unit,
    onLoggedOut: () -> Unit,
    onMessage: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val context = LocalContext.current
    val ageOptions = stringArrayResource(R.array.filter_age_options)
    val gameOptions = stringArrayResource(R.array.filter_game_options)

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) viewModel.importCsv(uri)
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.loadUserStats()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is AdminEvent.Message -> onMessage(event.text)
                AdminEvent.LoggedOut -> onLoggedOut()
                is AdminEvent.ShareExport -> {
                    val intent = Intent().apply {
                        if (event.uris.size == 1) {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_STREAM, event.uris[0])
                            type = event.mimeType
                        } else {
                            action = Intent.ACTION_SEND_MULTIPLE
                            putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(event.uris))
                            type = event.mimeType
                        }
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        putExtra(Intent.EXTRA_SUBJECT, event.title)
                    }
                    context.startActivity(Intent.createChooser(intent, event.title))
                }
                is AdminEvent.ImportSuccess -> {
                    onMessage(event.message)
                }
            }
        }
    }

    LaunchedEffect(state.ageFilter, state.gameFilter) {
        listState.scrollToItem(0)
    }

    AdminDialogs(viewModel, state, importLauncher::launch)

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(drawerContainerColor = NightElevated) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.admin_toolbar_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = Fog
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.admin_welcome_user, state.username),
                        color = FogMuted
                    )
                }
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                val itemColors = NavigationDrawerItemDefaults.colors(
                    unselectedContainerColor = Color.Transparent,
                    selectedContainerColor = GlowTeal.copy(alpha = 0.16f)
                )
                NavigationDrawerItem(
                    label = { Text(stringResource(R.string.export_backup)) },
                    selected = false,
                    icon = { Icon(Icons.Default.FileUpload, null, tint = GlowTeal) },
                    onClick = {
                        scope.launch { drawerState.close() }
                        viewModel.showExportDialog(true)
                    },
                    colors = itemColors
                )
                NavigationDrawerItem(
                    label = { Text(stringResource(R.string.import_backup)) },
                    selected = false,
                    icon = { Icon(Icons.Default.FileDownload, null, tint = GlowTeal) },
                    onClick = {
                        scope.launch { drawerState.close() }
                        viewModel.showImportDialog(true)
                    },
                    colors = itemColors
                )
                NavigationDrawerItem(
                    label = { Text(stringResource(R.string.logout)) },
                    selected = false,
                    icon = { Icon(Icons.AutoMirrored.Filled.Logout, null, tint = SimonRed) },
                    onClick = {
                        scope.launch { drawerState.close() }
                        viewModel.showLogoutDialog(true)
                    },
                    colors = itemColors
                )
            }
        }
    ) {
        ScreenScaffold {
            Scaffold(
                containerColor = Color.Transparent,
                topBar = {
                    SimonTopBar(
                        title = "PANEL",
                        subtitle = stringResource(R.string.admin_welcome_user, state.username),
                        onMenu = { scope.launch { drawerState.open() } }
                    )
                }
            ) { padding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(horizontal = 16.dp)
                ) {
                    StaggeredEnter(0) {
                        SectionLabel(
                            stringResource(R.string.admin_users_header),
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                    }
                    StaggeredEnter(1) {
                        FilterPanel(
                            ageLabel = stringResource(R.string.admin_filter_age),
                            ageOptions = ageOptions.toList(),
                            ageIndex = state.ageFilter,
                            onAgeSelected = viewModel::setAgeFilter,
                            gameLabel = stringResource(R.string.admin_filter_game),
                            gameOptions = gameOptions.toList(),
                            gameIndex = state.gameFilter,
                            onGameSelected = viewModel::setGameFilter
                        )
                    }
                    Spacer(Modifier.height(12.dp))

                    AnimatedVisibility(visible = state.emptyMessage != null) {
                        SoftCard {
                            Text(
                                text = state.emptyMessage.orEmpty(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
                                color = FogMuted
                            )
                        }
                    }

                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(state.filteredDetails, key = { it.summary.userId }) { detail ->
                            AdminUserCard(
                                detail = detail,
                                gameFilter = state.gameFilter,
                                onClick = {
                                    if (detail.summary.role != UserEntity.ROLE_ADMIN) {
                                        onOpenUser(detail.summary.userId)
                                    }
                                },
                                onDelete = { viewModel.requestDelete(detail) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminDialogs(
    viewModel: AdminViewModel,
    state: AdminUiState,
    onPickImport: (Array<String>) -> Unit
) {
    if (state.showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.showLogoutDialog(false) },
            title = { Text(stringResource(R.string.logout_confirm_title)) },
            text = { Text(stringResource(R.string.logout_confirm_message)) },
            confirmButton = {
                TextButton(onClick = viewModel::confirmLogout) {
                    Text(stringResource(R.string.logout_confirm_yes))
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.showLogoutDialog(false) }) {
                    Text(stringResource(android.R.string.cancel))
                }
            }
        )
    }
    if (state.showExportDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.showExportDialog(false) },
            title = { Text(stringResource(R.string.export_choose_title)) },
            text = { Text(stringResource(R.string.export_choose_message)) },
            confirmButton = {
                TextButton(onClick = { viewModel.startExport(ExportFormat.CSV) }) {
                    Text(stringResource(R.string.export_csv))
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { viewModel.startExport(ExportFormat.PDF) }) {
                        Text(stringResource(R.string.export_pdf))
                    }
                    TextButton(onClick = { viewModel.startExport(ExportFormat.BOTH) }) {
                        Text(stringResource(R.string.export_both))
                    }
                }
            }
        )
    }
    if (state.showImportDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.showImportDialog(false) },
            title = { Text(stringResource(R.string.import_choose_title)) },
            text = { Text(stringResource(R.string.import_choose_message)) },
            confirmButton = {
                TextButton(onClick = {
                    onPickImport(arrayOf("text/*", "text/csv", "text/comma-separated-values", "*/*"))
                }) {
                    Text(stringResource(R.string.import_pick_file))
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.showImportDialog(false) }) {
                    Text(stringResource(android.R.string.cancel))
                }
            }
        )
    }
    state.deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { viewModel.requestDelete(null) },
            title = { Text(stringResource(R.string.admin_delete_confirm_title)) },
            text = {
                Text(stringResource(R.string.admin_delete_confirm_message, target.summary.username))
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmDeleteUser) {
                    Text(stringResource(R.string.admin_delete_user))
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.requestDelete(null) }) {
                    Text(stringResource(android.R.string.cancel))
                }
            }
        )
    }
    state.exportReady?.let { ready ->
        val names = ready.fileNames.joinToString("\n") { "• $it" }
        AlertDialog(
            onDismissRequest = viewModel::dismissExportReady,
            title = { Text(stringResource(R.string.export_ready_title)) },
            text = {
                Text(stringResource(R.string.export_ready_message, names, ready.folderPath))
            },
            confirmButton = {
                TextButton(onClick = viewModel::shareExport) {
                    Text(stringResource(R.string.export_share_action))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissExportReady) {
                    Text(stringResource(android.R.string.ok))
                }
            }
        )
    }
}

@Composable
private fun FilterPanel(
    ageLabel: String,
    ageOptions: List<String>,
    ageIndex: Int,
    onAgeSelected: (Int) -> Unit,
    gameLabel: String,
    gameOptions: List<String>,
    gameIndex: Int,
    onGameSelected: (Int) -> Unit
) {
    val ageShort = listOf("Todas", "< 8", "8-12", "13-17", "18+")
    SoftCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel(ageLabel)
            SegmentedFilter(
                options = ageShort.take(ageOptions.size),
                selectedIndex = ageIndex,
                onSelected = onAgeSelected
            )
            SectionLabel(gameLabel)
            SegmentedFilter(
                options = gameOptions,
                selectedIndex = gameIndex,
                onSelected = onGameSelected,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun SegmentedFilter(
    options: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    maxLines: Int = 1
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(16.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        options.forEachIndexed { index, option ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) GlowTeal else Color.Transparent)
                    .clickable { onSelected(index) }
                    .padding(vertical = 8.dp, horizontal = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = option,
                    color = if (selected) Night else Fog,
                    fontWeight = if (selected) FontWeight.Black else FontWeight.Medium,
                    style = MaterialTheme.typography.labelLarge,
                    textAlign = TextAlign.Center,
                    maxLines = maxLines
                )
            }
        }
    }
}

@Composable
private fun AdminUserCard(
    detail: AdminUserDetail,
    gameFilter: Int,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val summary = detail.summary
    val isAdmin = summary.role == UserEntity.ROLE_ADMIN
    val improving = stringResource(R.string.admin_trend_improving)
    val declining = stringResource(R.string.admin_trend_declining)
    val stable = stringResource(R.string.admin_trend_stable)
    val insufficient = stringResource(R.string.admin_trend_insufficient)

    SoftCard(
        modifier = modifier
            .fillMaxWidth()
            .then(if (!isAdmin) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Column {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(summary.username, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                TextButton(onClick = onDelete) {
                    Text(stringResource(R.string.admin_delete_user), color = SimonRed)
                }
            }
            val roleText = if (isAdmin) {
                stringResource(R.string.admin_role_admin)
            } else {
                val age = if (summary.age > 0) {
                    stringResource(R.string.user_age_label, summary.age)
                } else {
                    stringResource(R.string.user_age_unknown)
                }
                "${stringResource(R.string.admin_role_user)}  ·  $age"
            }
            Text(roleText, color = FogMuted)

            if (isAdmin) {
                Text(
                    stringResource(R.string.admin_no_player_stats),
                    modifier = Modifier.padding(top = 8.dp),
                    color = FogMuted
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AccuracyRing(percent = detail.accuracyPercent, size = 96.dp, showCaption = false)
                    Spacer(Modifier.padding(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(
                                R.string.admin_user_summary,
                                summary.simonGames,
                                summary.tarjetasGames,
                                summary.totalHits,
                                summary.totalMisses
                            )
                        )
                        Text(
                            stringResource(R.string.admin_accuracy_label, detail.accuracyPercent),
                            fontWeight = FontWeight.Bold,
                            color = GlowTeal
                        )
                        Text(
                            GameFormatters.trendLabel(detail.trend, improving, declining, stable, insufficient),
                            color = GameFormatters.trendColor(detail.trend)
                        )
                        Text(
                            stringResource(R.string.admin_view_detail),
                            style = MaterialTheme.typography.labelSmall,
                            color = GlowTeal,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }

                val showSimon = gameFilter == 0 || gameFilter == 1
                val showTarjetas = gameFilter == 0 || gameFilter == 2
                val simonStats = GameFormatters.findTypeStats(detail.gameTypeStats, GameTypes.SIMON)
                val tarjetasStats = GameFormatters.findTypeStats(detail.gameTypeStats, GameTypes.TARJETAS)

                val hitsVsMisses = stringResource(R.string.chart_hits_vs_misses)
                val levelsProgress = stringResource(R.string.chart_levels_progress)
                val simonColors = stringResource(R.string.chart_simon_levels_therapy)
                val tarjetasAttempts = stringResource(R.string.chart_tarjetas_attempts)
                val tarjetasAnimals = stringResource(R.string.chart_tarjetas_animals)
                val stopped = stringResource(R.string.chart_stopped)
                val completedLabel = stringResource(R.string.chart_completed)

                if (showSimon) {
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SimonPad(size = 56.dp)
                        Spacer(Modifier.padding(8.dp))
                        Text(stringResource(R.string.chart_simon_title), fontWeight = FontWeight.Bold)
                    }
                    SimpleBarChart(
                        title = hitsVsMisses,
                        items = GameFormatters.hitsChartBars(
                            simonStats,
                            stringResource(R.string.stats_hits, simonStats.hits),
                            stringResource(R.string.stats_misses, simonStats.misses)
                        )
                    )
                    SimpleBarChart(
                        title = levelsProgress,
                        items = GameFormatters.simonLevelsBars(
                            detail.simonLevels,
                            { level -> context.getString(R.string.chart_level_stuck, level) },
                            { level -> context.getString(R.string.chart_level_passed, level) }
                        )
                    )
                    val simonAggregates = detail.simonLevelAggregates
                    if (simonAggregates.isNotEmpty()) {
                        SimonTherapyReport(
                            title = simonColors,
                            sessionLevels = emptyList(),
                            aggregateLevels = simonAggregates
                        )
                    }
                }
                if (showTarjetas) {
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AnimalCardPad(size = 56.dp)
                        Spacer(Modifier.padding(8.dp))
                        Text(stringResource(R.string.chart_tarjetas_title), fontWeight = FontWeight.Bold)
                    }
                    SimpleBarChart(
                        title = hitsVsMisses,
                        items = GameFormatters.hitsChartBars(
                            tarjetasStats,
                            stringResource(R.string.stats_hits, tarjetasStats.hits),
                            stringResource(R.string.stats_misses, tarjetasStats.misses)
                        )
                    )
                    SimpleBarChart(
                        title = tarjetasAttempts,
                        items = GameFormatters.tarjetasLevelsBars(
                            detail.tarjetasLevels,
                            { level -> context.getString(R.string.chart_attempts_label, level) },
                            stopped,
                            completedLabel
                        )
                    )
                    val animalBars = GameFormatters.tarjetasAnimalBars(
                        detail.tarjetasAnimalHits,
                        detail.tarjetasAnimalMisses
                    )
                    if (animalBars.isNotEmpty()) {
                        SimpleBarChart(title = tarjetasAnimals, items = animalBars)
                    }
                }
            }
        }
    }
}
