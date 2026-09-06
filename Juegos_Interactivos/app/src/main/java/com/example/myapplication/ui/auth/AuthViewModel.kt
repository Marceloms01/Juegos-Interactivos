package com.example.myapplication.ui.auth

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.R
import com.example.myapplication.auth.SessionManager
import com.example.myapplication.data.AppDatabase
import com.example.myapplication.data.DatabaseSeeder
import com.example.myapplication.data.UserEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AuthUiState(
    val ready: Boolean = false,
    val isLoggedIn: Boolean = false,
    val isAdmin: Boolean = false,
    val username: String = "",
    val password: String = "",
    val registerUsername: String = "",
    val registerPassword: String = "",
    val registerAge: String = "",
    val registerAsAdmin: Boolean = false,
    val loading: Boolean = false
)

sealed class AuthEvent {
    data class Message(val messageRes: Int? = null, val message: String? = null) : AuthEvent()
    data object NavigateHome : AuthEvent()
    data object NavigateAdmin : AuthEvent()
    data object NavigateBackToLogin : AuthEvent()
}

class AuthViewModel(application: Application) : AndroidViewModel(application) {
    private val sessionManager = SessionManager(application)
    private val db = AppDatabase.getInstance(application)

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<AuthEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<AuthEvent> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                DatabaseSeeder.seedUsersIfEmpty(db)
            }
            _uiState.update {
                it.copy(
                    ready = true,
                    isLoggedIn = sessionManager.isLoggedIn(),
                    isAdmin = sessionManager.isAdmin()
                )
            }
        }
    }

    fun onUsernameChange(value: String) = _uiState.update { it.copy(username = value) }
    fun onPasswordChange(value: String) = _uiState.update { it.copy(password = value) }
    fun onRegisterUsernameChange(value: String) = _uiState.update { it.copy(registerUsername = value) }
    fun onRegisterPasswordChange(value: String) = _uiState.update { it.copy(registerPassword = value) }
    fun onRegisterAgeChange(value: String) = _uiState.update { it.copy(registerAge = value) }
    fun onRegisterAsAdminChange(value: Boolean) = _uiState.update { it.copy(registerAsAdmin = value) }

    fun login() {
        val state = _uiState.value
        val username = state.username.trim()
        val password = state.password
        if (username.isEmpty() || password.isEmpty()) {
            _events.tryEmit(AuthEvent.Message(messageRes = R.string.login_empty_fields))
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(loading = true) }
            val user = withContext(Dispatchers.IO) {
                db.userDao().login(username, password)
            }
            _uiState.update { it.copy(loading = false) }
            if (user == null) {
                _events.emit(AuthEvent.Message(messageRes = R.string.login_invalid_credentials))
                return@launch
            }
            sessionManager.saveSession(user)
            if (sessionManager.isAdmin()) {
                _events.emit(AuthEvent.NavigateAdmin)
            } else {
                _events.emit(AuthEvent.NavigateHome)
            }
        }
    }

    fun register() {
        val state = _uiState.value
        val username = state.registerUsername.trim()
        val password = state.registerPassword
        val registerAsAdmin = state.registerAsAdmin
        val age = parseAge(state.registerAge.trim())

        if (username.isEmpty() || password.isEmpty()) {
            _events.tryEmit(AuthEvent.Message(messageRes = R.string.register_empty_fields))
            return
        }
        if (!registerAsAdmin && age == null) {
            _events.tryEmit(AuthEvent.Message(messageRes = R.string.age_invalid))
            return
        }

        val role = if (registerAsAdmin) UserEntity.ROLE_ADMIN else UserEntity.ROLE_USER
        val storedAge = if (registerAsAdmin) UserEntity.AGE_NOT_SET else age!!

        viewModelScope.launch {
            _uiState.update { it.copy(loading = true) }
            val existing = withContext(Dispatchers.IO) {
                db.userDao().getByUsername(username)
            }
            if (existing != null) {
                _uiState.update { it.copy(loading = false) }
                _events.emit(AuthEvent.Message(messageRes = R.string.register_username_taken))
                return@launch
            }
            withContext(Dispatchers.IO) {
                db.userDao().insert(UserEntity(username, password, role, storedAge))
            }
            _uiState.update { it.copy(loading = false) }
            _events.emit(AuthEvent.Message(messageRes = R.string.register_success))
            _events.emit(AuthEvent.NavigateBackToLogin)
        }
    }

    private fun parseAge(rawAge: String): Int? {
        if (rawAge.isEmpty()) return null
        return try {
            val age = rawAge.toInt()
            if (age in 1..120) age else null
        } catch (_: NumberFormatException) {
            null
        }
    }
}
