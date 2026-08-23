package com.example.myapplication.ui.admin

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapplication.R
import com.example.myapplication.ui.components.AccentRow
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
import com.example.myapplication.ui.components.simonFieldColors
import com.example.myapplication.ui.theme.Fog
import com.example.myapplication.ui.theme.FogMuted
import com.example.myapplication.ui.theme.GlowTeal
import com.example.myapplication.ui.theme.SimonBlue
import com.example.myapplication.ui.theme.SimonGreen
import com.example.myapplication.ui.theme.SimonRed

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun UserDetailScreen(
    viewModel: UserDetailViewModel,
    onBack: () -> Unit,
    onMessage: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val fieldColors = simonFieldColors()

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is UserDetailEvent.Message -> onMessage(event.text)
                UserDetailEvent.Close -> onBack()
            }
        }
    }

    if (state.showEditDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.showEditDialog(false) },
            title = { Text(stringResource(R.string.admin_edit_user_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = state.editUsername,
                        onValueChange = viewModel::onEditUsername,
                        label = { Text(stringResource(R.string.username_hint)) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        colors = fieldColors
                    )
                    OutlinedTextField(
                        value = state.editPassword,
                        onValueChange = viewModel::onEditPassword,
                        label = { Text(stringResource(R.string.password_hint)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        shape = MaterialTheme.shapes.medium,
                        colors = fieldColors
                    )
                    OutlinedTextField(
                        value = state.editAge,
                        onValueChange = viewModel::onEditAge,
                        label = { Text(stringResource(R.string.age_hint)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = MaterialTheme.shapes.medium,
                        colors = fieldColors
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::saveProfile) {
                    Text(stringResource(R.string.admin_edit_user_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.showEditDialog(false) }) {
                    Text(stringResource(android.R.string.cancel))
                }
            }
        )
    }

    state.deleteGameId?.let {
        AlertDialog(
            onDismissRequest = { viewModel.requestDeleteGame(null) },
            title = { Text(stringResource(R.string.admin_delete_session_confirm_title)) },
            text = { Text(stringResource(R.string.admin_delete_session_confirm_message)) },
            confirmButton = {
                TextButton(onClick = viewModel::confirmDeleteSession) {
                    Text(stringResource(R.string.admin_delete_session), color = SimonRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.requestDeleteGame(null) }) {
                    Text(stringResource(android.R.string.cancel))
                }
            }
        )
    }

    ScreenScaffold {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                SimonTopBar(
                    title = stringResource(R.string.user_detail_title),
                    subtitle = state.username,
                    onBack = onBack,
                    actions = {
                        IconButton(onClick = { viewModel.showEditDialog(true) }) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = stringResource(R.string.admin_edit_user),
                                tint = GlowTeal
                            )
                        }
                    }
                )
            }
        ) { padding ->
            if (state.loading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = GlowTeal)
                }
                return@Scaffold
            }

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
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    state.username,
                                    style = MaterialTheme.typography.headlineLarge,
                                    fontWeight = FontWeight.Black
                                )
                                Text(state.meta, color = FogMuted)
                                Spacer(Modifier.height(12.dp))
                                AccuracyRing(percent = state.accuracyPercent)
                                Spacer(Modifier.height(8.dp))
                                Text(state.summary, color = Fog)
                                Text(state.accuracy, fontWeight = FontWeight.Bold, color = GlowTeal)
                                Text(state.trendLabel, color = state.trendColor, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
                item {
                    StaggeredEnter(1) {
                        SoftCard(tint = SimonGreen.copy(alpha = 0.12f)) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    SimonPad(size = 64.dp)
                                    Spacer(Modifier.padding(8.dp))
                                    SectionLabel(stringResource(R.string.chart_simon_title))
                                }
                                Spacer(Modifier.height(8.dp))
                                SimpleBarChart(
                                    title = stringResource(R.string.chart_hits_vs_misses),
                                    items = state.simonHitsBars
                                )
                                SimpleBarChart(
                                    title = stringResource(R.string.chart_levels_progress),
                                    items = state.simonLevelsBars
                                )
                                if (state.simonLevelAggregates.isNotEmpty() ||
                                    state.latestSimonLevels.isNotEmpty()
                                ) {
                                    SimonTherapyReport(
                                        title = if (state.latestSimonLevels.isNotEmpty()) {
                                            stringResource(R.string.chart_simon_latest_session)
                                        } else {
                                            stringResource(R.string.chart_simon_levels_therapy)
                                        },
                                        sessionLevels = state.latestSimonLevels,
                                        aggregateLevels = state.simonLevelAggregates
                                    )
                                }
                            }
                        }
                    }
                }
                item {
                    StaggeredEnter(2) {
                        SoftCard(tint = SimonBlue.copy(alpha = 0.12f)) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    AnimalCardPad(size = 64.dp)
                                    Spacer(Modifier.padding(8.dp))
                                    SectionLabel(stringResource(R.string.chart_tarjetas_title))
                                }
                                Spacer(Modifier.height(8.dp))
                                SimpleBarChart(
                                    title = stringResource(R.string.chart_hits_vs_misses),
                                    items = state.tarjetasHitsBars
                                )
                                SimpleBarChart(
                                    title = stringResource(R.string.chart_tarjetas_attempts),
                                    items = state.tarjetasLevelsBars
                                )
                                if (state.tarjetasAnimalBars.isNotEmpty()) {
                                    SimpleBarChart(
                                        title = stringResource(R.string.chart_tarjetas_animals),
                                        items = state.tarjetasAnimalBars
                                    )
                                }
                            }
                        }
                    }
                }
                item {
                    SectionLabel(state.historyHeader)
                }
                item {
                    AnimatedVisibility(
                        visible = state.historyRows.isEmpty(),
                        enter = fadeIn() + scaleIn()
                    ) {
                        SoftCard {
                            Text(
                                text = stringResource(R.string.user_detail_empty_history),
                                color = FogMuted
                            )
                        }
                    }
                }
                itemsIndexed(state.historyRows, key = { _, row -> row.gameId }) { index, row ->
                    AccentRow(index = index, modifier = Modifier.animateItem()) {
                        Text(
                            text = row.text,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodySmall,
                            color = Fog
                        )
                        TextButton(onClick = { viewModel.requestDeleteGame(row.gameId) }) {
                            Text(stringResource(R.string.admin_delete_session), color = SimonRed)
                        }
                    }
                }
            }
        }
    }
}
