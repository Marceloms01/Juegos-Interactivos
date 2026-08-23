package com.example.myapplication.ui.admin

import android.app.Application
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.R
import com.example.myapplication.data.AppDatabase
import com.example.myapplication.data.GameEntity
import com.example.myapplication.data.GameTypes
import com.example.myapplication.data.StatsHelper
import com.example.myapplication.ui.components.BarItem
import com.example.myapplication.ui.util.GameFormatters
import com.example.myapplication.data.SimonLevelAggregate
import com.example.myapplication.data.SimonLevelRecord
import com.example.myapplication.ui.util.SessionAnalytics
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

data class HistoryRowUi(
    val gameId: Int,
    val text: String
)

data class UserDetailUiState(
    val loading: Boolean = true,
    val notFound: Boolean = false,
    val username: String = "",
    val meta: String = "",
    val summary: String = "",
    val accuracy: String = "",
    val accuracyPercent: Float = 0f,
    val trendLabel: String = "",
    val trendColor: Color = Color.Gray,
    val simonHitsBars: List<BarItem> = emptyList(),
    val simonLevelsBars: List<BarItem> = emptyList(),
    val simonLevelAggregates: List<SimonLevelAggregate> = emptyList(),
    val latestSimonLevels: List<SimonLevelRecord> = emptyList(),
    val tarjetasHitsBars: List<BarItem> = emptyList(),
    val tarjetasLevelsBars: List<BarItem> = emptyList(),
    val tarjetasAnimalBars: List<BarItem> = emptyList(),
    val historyHeader: String = "",
    val historyRows: List<HistoryRowUi> = emptyList(),
    val showEditDialog: Boolean = false,
    val editUsername: String = "",
    val editPassword: String = "",
    val editAge: String = "",
    val deleteGameId: Int? = null
)

sealed class UserDetailEvent {
    data class Message(val text: String) : UserDetailEvent()
    data object Close : UserDetailEvent()
}

class UserDetailViewModel(
    application: Application,
    private val userId: Int
) : AndroidViewModel(application) {
    private val app = application
    private val db = AppDatabase.getInstance(application)

    private val _uiState = MutableStateFlow(UserDetailUiState())
    val uiState: StateFlow<UserDetailUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<UserDetailEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UserDetailEvent> = _events.asSharedFlow()

    init {
        if (userId <= 0) {
            _events.tryEmit(UserDetailEvent.Close)
        } else {
            loadUserDetail()
        }
    }

    fun showEditDialog(show: Boolean) {
        if (show) {
            val s = _uiState.value
            _uiState.update {
                it.copy(
                    showEditDialog = true,
                    editUsername = s.username,
                    editPassword = it.editPassword.ifEmpty { "" },
                    editAge = it.editAge
                )
            }
            // Reload password/age from DB when opening
            viewModelScope.launch {
                val user = withContext(Dispatchers.IO) { db.userDao().getById(userId) } ?: return@launch
                _uiState.update {
                    it.copy(
                        editUsername = user.username,
                        editPassword = user.password,
                        editAge = if (user.age > 0) user.age.toString() else ""
                    )
                }
            }
        } else {
            _uiState.update { it.copy(showEditDialog = false) }
        }
    }

    fun onEditUsername(v: String) = _uiState.update { it.copy(editUsername = v) }
    fun onEditPassword(v: String) = _uiState.update { it.copy(editPassword = v) }
    fun onEditAge(v: String) = _uiState.update { it.copy(editAge = v) }
    fun requestDeleteGame(id: Int?) = _uiState.update { it.copy(deleteGameId = id) }

    fun loadUserDetail() {
        viewModelScope.launch {
            val completed = app.getString(R.string.game_result_completed)
            val stopped = app.getString(R.string.game_result_stopped)
            val improving = app.getString(R.string.admin_trend_improving)
            val declining = app.getString(R.string.admin_trend_declining)
            val stable = app.getString(R.string.admin_trend_stable)
            val insufficient = app.getString(R.string.admin_trend_insufficient)

            val loaded = withContext(Dispatchers.IO) {
                val user = db.userDao().getById(userId)
                if (user == null || user.isAdmin) return@withContext null

                val gamesDesc = db.gameDao().getResultsByUserId(userId)
                val gamesAsc = db.gameDao().getResultsByUserIdAsc(userId)
                val simonGames = db.gameDao().getGameCountByUserIdAndType(userId, GameTypes.SIMON)
                val tarjetasGames = db.gameDao().getGameCountByUserIdAndType(userId, GameTypes.TARJETAS)
                val hits = db.gameDao().getTotalHitsByUserId(userId)
                val misses = db.gameDao().getTotalMissesByUserId(userId)
                val accuracy = StatsHelper.accuracyPercent(hits, misses)
                val trend = StatsHelper.computeTrend(gamesAsc)
                val typeStats = db.gameDao().getGameTypeStatsByUserId(userId)
                val simonLevels = db.gameDao().getSimonLevelDistribution(userId)
                val tarjetasLevels = db.gameDao().getTarjetasLevelDistribution(userId)

                DetailLoad(
                    username = user.username,
                    password = user.password,
                    age = user.age,
                    simonGames = simonGames,
                    tarjetasGames = tarjetasGames,
                    hits = hits,
                    misses = misses,
                    accuracy = accuracy,
                    trend = trend,
                    games = gamesDesc,
                    typeStats = typeStats,
                    simonLevels = simonLevels,
                    tarjetasLevels = tarjetasLevels
                )
            }

            if (loaded == null) {
                _uiState.update { it.copy(loading = false, notFound = true) }
                _events.emit(UserDetailEvent.Close)
                return@launch
            }

            val ageText = if (loaded.age > 0) {
                app.getString(R.string.user_age_label, loaded.age)
            } else {
                app.getString(R.string.user_age_unknown)
            }
            val simonStats = GameFormatters.findTypeStats(loaded.typeStats, GameTypes.SIMON)
            val tarjetasStats = GameFormatters.findTypeStats(loaded.typeStats, GameTypes.TARJETAS)
            val simonAggregates = SessionAnalytics.aggregateSimonLevels(loaded.games)
            val latestSimon = loaded.games.firstOrNull { it.gameType == GameTypes.SIMON }
                ?.let { SessionAnalytics.parseSimonDetail(it.sessionDetail).levels }
                ?: emptyList()
            val (animalHits, animalMisses) = SessionAnalytics.aggregateTarjetas(loaded.games)

            _uiState.update {
                it.copy(
                    loading = false,
                    username = loaded.username,
                    editPassword = loaded.password,
                    editAge = if (loaded.age > 0) loaded.age.toString() else "",
                    meta = "${app.getString(R.string.admin_role_user)}  ·  $ageText",
                    summary = app.getString(
                        R.string.admin_user_summary,
                        loaded.simonGames,
                        loaded.tarjetasGames,
                        loaded.hits,
                        loaded.misses
                    ),
                    accuracy = app.getString(R.string.admin_accuracy_label, loaded.accuracy),
                    accuracyPercent = loaded.accuracy,
                    trendLabel = GameFormatters.trendLabel(
                        loaded.trend, improving, declining, stable, insufficient
                    ),
                    trendColor = GameFormatters.trendColor(loaded.trend),
                    simonHitsBars = GameFormatters.hitsChartBars(
                        simonStats,
                        app.getString(R.string.stats_hits, simonStats.hits),
                        app.getString(R.string.stats_misses, simonStats.misses)
                    ),
                    simonLevelsBars = GameFormatters.simonLevelsBars(
                        loaded.simonLevels,
                        { app.getString(R.string.chart_level_stuck, it) },
                        { app.getString(R.string.chart_level_passed, it) }
                    ),
                    simonLevelAggregates = simonAggregates,
                    latestSimonLevels = latestSimon,
                    tarjetasHitsBars = GameFormatters.hitsChartBars(
                        tarjetasStats,
                        app.getString(R.string.stats_hits, tarjetasStats.hits),
                        app.getString(R.string.stats_misses, tarjetasStats.misses)
                    ),
                    tarjetasLevelsBars = GameFormatters.tarjetasLevelsBars(
                        loaded.tarjetasLevels,
                        { app.getString(R.string.chart_attempts_label, it) },
                        app.getString(R.string.chart_stopped),
                        app.getString(R.string.chart_completed)
                    ),
                    tarjetasAnimalBars = GameFormatters.tarjetasAnimalBars(animalHits, animalMisses),
                    historyHeader = "${app.getString(R.string.user_detail_history)} (${loaded.games.size})",
                    historyRows = loaded.games.map { game ->
                        HistoryRowUi(
                            gameId = game.id,
                            text = GameFormatters.formatHistoryRowDetail(game, completed, stopped)
                        )
                    }
                )
            }
        }
    }

    fun confirmDeleteSession() {
        val gameId = _uiState.value.deleteGameId ?: return
        _uiState.update { it.copy(deleteGameId = null) }
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val game = db.gameDao().getById(gameId) ?: return@withContext
                if (game.userId != userId) return@withContext
                db.gameDao().deleteById(gameId)
            }
            _events.emit(UserDetailEvent.Message(app.getString(R.string.admin_delete_session_success)))
            loadUserDetail()
        }
    }

    fun saveProfile() {
        val state = _uiState.value
        val username = state.editUsername.trim()
        val password = state.editPassword
        val age = parseAge(state.editAge.trim())
        if (username.isEmpty() || password.isEmpty()) {
            _events.tryEmit(UserDetailEvent.Message(app.getString(R.string.register_empty_fields)))
            return
        }
        if (age == null) {
            _events.tryEmit(UserDetailEvent.Message(app.getString(R.string.age_invalid)))
            return
        }
        viewModelScope.launch {
            val taken = withContext(Dispatchers.IO) {
                db.userDao().getByUsernameExcludingId(username, userId)
            }
            if (taken != null) {
                _events.emit(UserDetailEvent.Message(app.getString(R.string.register_username_taken)))
                return@launch
            }
            withContext(Dispatchers.IO) {
                db.userDao().updateProfile(userId, username, password, age)
            }
            _uiState.update { it.copy(showEditDialog = false) }
            _events.emit(UserDetailEvent.Message(app.getString(R.string.admin_edit_user_success)))
            loadUserDetail()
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

    private data class DetailLoad(
        val username: String,
        val password: String,
        val age: Int,
        val simonGames: Int,
        val tarjetasGames: Int,
        val hits: Int,
        val misses: Int,
        val accuracy: Float,
        val trend: StatsHelper.Trend,
        val games: List<GameEntity>,
        val typeStats: List<com.example.myapplication.data.GameTypeStats>,
        val simonLevels: List<com.example.myapplication.data.LevelDistribution>,
        val tarjetasLevels: List<com.example.myapplication.data.LevelDistribution>
    )
}
