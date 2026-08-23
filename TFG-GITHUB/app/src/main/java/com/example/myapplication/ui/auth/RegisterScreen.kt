package com.example.myapplication.ui.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.example.myapplication.ui.components.BrandMark
import com.example.myapplication.ui.components.PressScaleButton
import com.example.myapplication.ui.components.ScreenScaffold
import com.example.myapplication.ui.components.SoftCard
import com.example.myapplication.ui.components.StaggeredEnter
import com.example.myapplication.ui.components.simonFieldColors
import com.example.myapplication.ui.theme.Fog
import com.example.myapplication.ui.theme.GlowTeal
import com.example.myapplication.ui.theme.Night

@Composable
fun RegisterScreen(
    viewModel: AuthViewModel,
    onBack: () -> Unit,
    onMessage: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val emptyFields = stringResource(R.string.register_empty_fields)
    val ageInvalid = stringResource(R.string.age_invalid)
    val usernameTaken = stringResource(R.string.register_username_taken)
    val success = stringResource(R.string.register_success)
    val fieldColors = simonFieldColors()

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is AuthEvent.Message -> {
                    val msg = when (event.messageRes) {
                        R.string.register_empty_fields -> emptyFields
                        R.string.age_invalid -> ageInvalid
                        R.string.register_username_taken -> usernameTaken
                        R.string.register_success -> success
                        else -> event.message
                    }
                    if (msg != null) onMessage(msg)
                }
                AuthEvent.NavigateBackToLogin -> onBack()
                else -> Unit
            }
        }
    }

    ScreenScaffold {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            StaggeredEnter(0) {
                BrandMark(
                    subtitle = stringResource(R.string.register_subtitle),
                    large = false
                )
            }
            Spacer(Modifier.height(20.dp))
            StaggeredEnter(1) {
                SoftCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            "NUEVA CUENTA",
                            style = MaterialTheme.typography.labelSmall,
                            color = GlowTeal
                        )
                        Text(
                            stringResource(R.string.register_title),
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            stringResource(R.string.register_role_label),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val chipColors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GlowTeal,
                                selectedLabelColor = Night,
                                containerColor = Color.White.copy(alpha = 0.08f),
                                labelColor = Fog
                            )
                            FilterChip(
                                selected = !state.registerAsAdmin,
                                onClick = { viewModel.onRegisterAsAdminChange(false) },
                                label = { Text(stringResource(R.string.register_role_user)) },
                                colors = chipColors
                            )
                            FilterChip(
                                selected = state.registerAsAdmin,
                                onClick = { viewModel.onRegisterAsAdminChange(true) },
                                label = { Text(stringResource(R.string.register_role_admin)) },
                                colors = chipColors
                            )
                        }
                        AnimatedVisibility(
                            visible = !state.registerAsAdmin,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            OutlinedTextField(
                                value = state.registerAge,
                                onValueChange = viewModel::onRegisterAgeChange,
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text(stringResource(R.string.age_hint)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = MaterialTheme.shapes.medium,
                                colors = fieldColors
                            )
                        }
                        OutlinedTextField(
                            value = state.registerUsername,
                            onValueChange = viewModel::onRegisterUsernameChange,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.username_hint)) },
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                            colors = fieldColors
                        )
                        OutlinedTextField(
                            value = state.registerPassword,
                            onValueChange = viewModel::onRegisterPasswordChange,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.password_hint)) },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            shape = MaterialTheme.shapes.medium,
                            colors = fieldColors
                        )
                        PressScaleButton(
                            onClick = viewModel::register,
                            enabled = !state.loading
                        ) {
                            Text(stringResource(R.string.register_button), fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
            TextButton(onClick = onBack) {
                Text(
                    stringResource(R.string.register_back_to_login),
                    fontWeight = FontWeight.Bold,
                    color = GlowTeal
                )
            }
        }
    }
}
