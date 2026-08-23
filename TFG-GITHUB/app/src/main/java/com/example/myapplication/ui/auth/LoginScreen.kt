package com.example.myapplication.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.example.myapplication.ui.theme.GlowTeal

@Composable
fun LoginScreen(
    viewModel: AuthViewModel,
    onNavigateRegister: () -> Unit,
    onNavigateHome: () -> Unit,
    onNavigateAdmin: () -> Unit,
    onMessage: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val emptyFields = stringResource(R.string.login_empty_fields)
    val invalidCredentials = stringResource(R.string.login_invalid_credentials)
    val fieldColors = simonFieldColors()

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is AuthEvent.Message -> {
                    val msg = when {
                        event.message != null -> event.message
                        event.messageRes == R.string.login_empty_fields -> emptyFields
                        event.messageRes == R.string.login_invalid_credentials -> invalidCredentials
                        else -> null
                    }
                    if (msg != null) onMessage(msg)
                }
                AuthEvent.NavigateHome -> onNavigateHome()
                AuthEvent.NavigateAdmin -> onNavigateAdmin()
                else -> Unit
            }
        }
    }

    ScreenScaffold {
        if (!state.ready) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    BrandMark(subtitle = "", large = false)
                    Spacer(Modifier.height(16.dp))
                    CircularProgressIndicator(color = GlowTeal)
                }
            }
            return@ScreenScaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            StaggeredEnter(0) {
                BrandMark(subtitle = stringResource(R.string.login_subtitle))
            }
            Spacer(Modifier.height(28.dp))
            StaggeredEnter(2) {
                SoftCard {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text(
                            "ENTRAR",
                            style = MaterialTheme.typography.labelSmall,
                            color = GlowTeal
                        )
                        Text(
                            "Bienvenido",
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Black
                        )
                        OutlinedTextField(
                            value = state.username,
                            onValueChange = viewModel::onUsernameChange,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.username_hint)) },
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                            colors = fieldColors
                        )
                        OutlinedTextField(
                            value = state.password,
                            onValueChange = viewModel::onPasswordChange,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.password_hint)) },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            shape = MaterialTheme.shapes.medium,
                            colors = fieldColors
                        )
                        PressScaleButton(
                            onClick = viewModel::login,
                            enabled = !state.loading
                        ) {
                            Text(
                                stringResource(R.string.login_button),
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
            }
            StaggeredEnter(3) {
                TextButton(onClick = onNavigateRegister) {
                    Text(
                        stringResource(R.string.go_to_register),
                        fontWeight = FontWeight.Bold,
                        color = GlowTeal
                    )
                }
            }
        }
    }
}
