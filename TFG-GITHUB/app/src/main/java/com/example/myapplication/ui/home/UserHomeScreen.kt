package com.example.myapplication.ui.home

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapplication.R
import com.example.myapplication.ui.components.AccentRow
import com.example.myapplication.ui.components.AccuracyRing
import com.example.myapplication.ui.components.AnimalCardPad
import com.example.myapplication.ui.components.BtStatusBanner
import com.example.myapplication.ui.components.MonospacePacket
import com.example.myapplication.ui.components.PressScaleButton
import com.example.myapplication.ui.components.ScreenScaffold
import com.example.myapplication.ui.components.SectionLabel
import com.example.myapplication.ui.components.SimonPad
import com.example.myapplication.ui.components.SimonTopBar
import com.example.myapplication.ui.components.SoftCard
import com.example.myapplication.ui.components.StatTile
import com.example.myapplication.ui.components.StaggeredEnter
import com.example.myapplication.ui.components.simonFieldColors
import com.example.myapplication.ui.theme.ErrorRed
import com.example.myapplication.ui.theme.Fog
import com.example.myapplication.ui.theme.FogMuted
import com.example.myapplication.ui.theme.GlowTeal
import com.example.myapplication.ui.theme.NightElevated
import com.example.myapplication.ui.theme.SimonBlue
import com.example.myapplication.ui.theme.SimonGreen
import com.example.myapplication.ui.theme.SimonRed
import com.example.myapplication.ui.theme.SimonYellow
import com.example.myapplication.ui.theme.SuccessGreen
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun UserHomeScreen(
    viewModel: UserHomeViewModel,
    onLoggedOut: () -> Unit,
    onMessage: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val fieldColors = simonFieldColors()

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> viewModel.onBtPermissionResult(granted) }

    LaunchedEffect(state.needsBtPermission) {
        if (state.needsBtPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is UserHomeEvent.Message -> onMessage(event.text)
                UserHomeEvent.LoggedOut -> onLoggedOut()
            }
        }
    }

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

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(drawerContainerColor = NightElevated) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = Fog
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.user_welcome, state.username),
                        style = MaterialTheme.typography.bodyMedium,
                        color = FogMuted
                    )
                }
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                val itemColors = NavigationDrawerItemDefaults.colors(
                    unselectedContainerColor = Color.Transparent,
                    selectedContainerColor = GlowTeal.copy(alpha = 0.16f)
                )
                NavigationDrawerItem(
                    label = { Text(stringResource(R.string.nav_bluetooth)) },
                    selected = false,
                    icon = { Icon(Icons.Default.Bluetooth, contentDescription = null, tint = GlowTeal) },
                    onClick = {
                        scope.launch { drawerState.close() }
                        viewModel.tryConnectBluetooth()
                    },
                    colors = itemColors
                )
                NavigationDrawerItem(
                    label = { Text(stringResource(R.string.logout)) },
                    selected = false,
                    icon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = SimonRed) },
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
                        title = stringResource(R.string.app_name),
                        subtitle = stringResource(R.string.user_welcome, state.username),
                        onMenu = { scope.launch { drawerState.open() } }
                    )
                }
            ) { padding ->
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        StaggeredEnter(0) {
                            SoftCard {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "Hola, ${state.username}",
                                        style = MaterialTheme.typography.headlineLarge,
                                        fontWeight = FontWeight.Black
                                    )
                                    Text(
                                        text = state.trendLabel,
                                        color = when (state.trendImproving) {
                                            true -> SuccessGreen
                                            false -> ErrorRed
                                            null -> FogMuted
                                        },
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(Modifier.height(16.dp))
                                    AccuracyRing(percent = state.accuracyPercent)
                                    Spacer(Modifier.height(8.dp))
                                    Text(state.accuracyLabel, color = FogMuted)
                                }
                            }
                        }
                    }
                    item {
                        StaggeredEnter(1) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SectionLabel("Rendimiento")
                                SoftCard(tint = SimonGreen.copy(alpha = 0.12f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        SimonPad(size = 92.dp)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(R.string.stats_simon_games),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = FogMuted
                                            )
                                            Text(
                                                text = state.simonGames.toString(),
                                                style = MaterialTheme.typography.headlineLarge,
                                                fontWeight = FontWeight.Black,
                                                color = SimonGreen
                                            )
                                        }
                                    }
                                }
                                SoftCard(tint = SimonBlue.copy(alpha = 0.12f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        AnimalCardPad(size = 92.dp)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(R.string.stats_tarjetas_games),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = FogMuted
                                            )
                                            Text(
                                                text = state.tarjetasGames.toString(),
                                                style = MaterialTheme.typography.headlineLarge,
                                                fontWeight = FontWeight.Black,
                                                color = SimonBlue
                                            )
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    StatTile("Aciertos", state.hits.toString(), SuccessGreen, Modifier.weight(1f), state.hits)
                                    StatTile("Fallos", state.misses.toString(), ErrorRed, Modifier.weight(1f), state.misses)
                                }
                            }
                        }
                    }
                    item {
                        StaggeredEnter(2) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SectionLabel("Conexión")
                                BtStatusBanner(state.btStatus, state.btConnected)
                                PressScaleButton(onClick = viewModel::tryConnectBluetooth) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Default.Bluetooth,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.size(8.dp))
                                        Text(state.connectButtonLabel, fontWeight = FontWeight.Black)
                                    }
                                }
                            }
                        }
                    }
                    item {
                        StaggeredEnter(3) {
                            SoftCard(tint = SimonYellow.copy(alpha = 0.12f)) {
                                Column {
                                    SectionLabel("Última partida")
                                    Spacer(Modifier.height(8.dp))
                                    AnimatedContent(
                                        targetState = state.lastGame.gameType,
                                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                                        label = "gameType"
                                    ) { type ->
                                        Text(
                                            type,
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.Black,
                                            color = SimonRed
                                        )
                                    }
                                    Text("Resultado: ${state.lastGame.result}", color = Fog)
                                    Text(
                                        state.lastGame.recordTime,
                                        color = FogMuted,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        StatTile("Aciertos", state.lastGame.hits, SuccessGreen, Modifier.weight(1f))
                                        StatTile("Fallos", state.lastGame.misses, ErrorRed, Modifier.weight(1f))
                                        StatTile(
                                            state.lastGame.extraLabel,
                                            state.lastGame.extraValue,
                                            SimonBlue,
                                            Modifier.weight(1f)
                                        )
                                    }
                                    AnimatedVisibility(
                                        visible = state.lastGame.failDetail.isNotEmpty(),
                                        enter = fadeIn() + expandVertically()
                                    ) {
                                        Text(
                                            text = state.lastGame.failDetail,
                                            color = ErrorRed,
                                            modifier = Modifier.padding(top = 8.dp),
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                    Text("Duración: ${state.lastGame.duration}", modifier = Modifier.padding(top = 8.dp))
                                    Spacer(Modifier.height(8.dp))
                                    MonospacePacket("Paquete: ${state.lastGame.rawPacket}")
                                }
                            }
                        }
                    }
                    item {
                        SectionLabel(state.historyHeader)
                    }
                    itemsIndexed(state.historyRows, key = { _, row -> row }) { index, row ->
                        AccentRow(index = index, modifier = Modifier.animateItem()) {
                            Text(
                                row,
                                style = MaterialTheme.typography.bodySmall,
                                color = Fog,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    item {
                        OutlinedButton(
                            onClick = viewModel::toggleAdvanced,
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateContentSize(),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(
                                if (state.advancedExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = GlowTeal
                            )
                            Text(
                                if (state.advancedExpanded) "Ocultar opciones avanzadas"
                                else "Opciones avanzadas",
                                color = Fog
                            )
                        }
                    }
                    item {
                        AnimatedVisibility(
                            visible = state.advancedExpanded,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            SoftCard {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedTextField(
                                        value = state.syncUrl,
                                        onValueChange = viewModel::onSyncUrlChange,
                                        modifier = Modifier.fillMaxWidth(),
                                        label = { Text("URL sync (opcional)") },
                                        singleLine = true,
                                        shape = MaterialTheme.shapes.medium,
                                        colors = fieldColors
                                    )
                                    PressScaleButton(onClick = viewModel::saveSyncUrl) {
                                        Text("Guardar URL Sync", fontWeight = FontWeight.Black)
                                    }
                                    OutlinedTextField(
                                        value = state.packetInput,
                                        onValueChange = viewModel::onPacketInputChange,
                                        modifier = Modifier.fillMaxWidth(),
                                        label = { Text("Prueba manual: S,... o T,...") },
                                        singleLine = true,
                                        shape = MaterialTheme.shapes.medium,
                                        colors = fieldColors
                                    )
                                    PressScaleButton(onClick = viewModel::saveManualPacket) {
                                        Text("Guardar paquete manual", fontWeight = FontWeight.Black)
                                    }
                                    PressScaleButton(onClick = viewModel::forceSync) {
                                        Text("Forzar sincronización", fontWeight = FontWeight.Black)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
