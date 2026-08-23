package com.example.myapplication.ui.home

import android.Manifest
import android.app.Application
import android.bluetooth.BluetoothDevice
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import com.example.myapplication.R
import com.example.myapplication.auth.SessionManager
import com.example.myapplication.bluetooth.BLuetoothManager
import com.example.myapplication.data.AppDatabase
import com.example.myapplication.data.GameEntity
import com.example.myapplication.data.GameTypes
import com.example.myapplication.data.StatsHelper
import com.example.myapplication.network.SyncWorker
import com.example.myapplication.ui.util.GameFormatters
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class LastGameUi(
    val gameType: String = "—",
    val result: String = "—",
    val recordTime: String = "Esperando datos del ESP32...",
    val hits: String = "—",
    val misses: String = "—",
    val extraLabel: String = "Nivel",
    val extraValue: String = "—",
    val failDetail: String = "",
    val duration: String = "—",
    val rawPacket: String = "—"
)

data class UserHomeUiState(
    val username: String = "",
    val simonGames: Int = 0,
    val tarjetasGames: Int = 0,
    val hits: Int = 0,
    val misses: Int = 0,
    val accuracyLabel: String = "",
    val accuracyPercent: Float = 0f,
    val trendLabel: String = "",
    val trendImproving: Boolean? = null,
    val btStatus: String = "Desconectado",
    val btConnected: Boolean = false,
    val connectButtonLabel: String = "Conectar ESP32 por Bluetooth",
    val lastGame: LastGameUi = LastGameUi(),
    val historyHeader: String = "Historial (0 partidas)",
    val historyRows: List<String> = emptyList(),
    val syncUrl: String = "",
    val packetInput: String = "",
    val advancedExpanded: Boolean = false,
    val showLogoutDialog: Boolean = false,
    val needsBtPermission: Boolean = false
)

sealed class UserHomeEvent {
    data class Message(val text: String) : UserHomeEvent()
    data object LoggedOut : UserHomeEvent()
}

class UserHomeViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application
    private val sessionManager = SessionManager(application)
    private val db = AppDatabase.getInstance(application)
    private val bluetoothManager = BLuetoothManager()
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    private val userId = sessionManager.getUserId()

    private val _uiState = MutableStateFlow(
        UserHomeUiState(username = sessionManager.getUsername())
    )
    val uiState: StateFlow<UserHomeUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<UserHomeEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<UserHomeEvent> = _events.asSharedFlow()

    init {
        setupSyncWorker()
        loadUserData()
        val deviceHint = BLuetoothManager.ESP32_DEVICE_NAME
        _uiState.update {
            it.copy(btStatus = "Desconectado — empareja $deviceHint")
        }
        val prefs = app.getSharedPreferences(SyncWorker.PREFS_NAME, Application.MODE_PRIVATE)
        _uiState.update {
            it.copy(syncUrl = prefs.getString(SyncWorker.KEY_SYNC_URL, "") ?: "")
        }
    }

    fun onSyncUrlChange(value: String) = _uiState.update { it.copy(syncUrl = value) }
    fun onPacketInputChange(value: String) = _uiState.update { it.copy(packetInput = value) }
    fun toggleAdvanced() = _uiState.update { it.copy(advancedExpanded = !it.advancedExpanded) }
    fun showLogoutDialog(show: Boolean) = _uiState.update { it.copy(showLogoutDialog = show) }
    fun clearBtPermissionRequest() = _uiState.update { it.copy(needsBtPermission = false) }

    fun confirmLogout() {
        sessionManager.logout()
        bluetoothManager.disconnect()
        _events.tryEmit(UserHomeEvent.LoggedOut)
    }

    fun tryConnectBluetooth() {
        if (bluetoothManager.isListening) {
            bluetoothManager.disconnect()
            _uiState.update {
                it.copy(
                    btStatus = "Desconectando...",
                    connectButtonLabel = "Conectar ESP32 por Bluetooth",
                    btConnected = false
                )
            }
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val granted = ContextCompat.checkSelfPermission(
                app, Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                _uiState.update { it.copy(needsBtPermission = true) }
                return
            }
        }
        connectToEsp32()
    }

    fun onBtPermissionResult(granted: Boolean) {
        clearBtPermissionRequest()
        if (granted) {
            connectToEsp32()
        } else {
            _events.tryEmit(UserHomeEvent.Message("Permiso Bluetooth necesario"))
        }
    }

    private fun connectToEsp32() {
        if (!bluetoothManager.isBluetoothAvailableAndEnabled) {
            _events.tryEmit(UserHomeEvent.Message("Activa Bluetooth en el movil"))
            return
        }
        val device: BluetoothDevice? = bluetoothManager.findBondedEsp32()
        if (device == null) {
            _events.tryEmit(
                UserHomeEvent.Message(
                    "No encontrado. Empareja ${BLuetoothManager.ESP32_DEVICE_NAME} en Ajustes > Bluetooth"
                )
            )
            _uiState.update { it.copy(btStatus = "Sin emparejar — ve a Ajustes Bluetooth") }
            return
        }

        _uiState.update { it.copy(btStatus = "Conectando...") }
        bluetoothManager.connectAndListen(device, object : BLuetoothManager.OnGamePacketListener {
            override fun onPacket(entity: GameEntity) {
                val raw = GameFormatters.buildRawPacket(entity)
                viewModelScope.launch {
                    saveGameLocally(entity, raw)
                    val completed = app.getString(R.string.game_result_completed)
                    val stopped = app.getString(R.string.game_result_stopped)
                    _events.emit(
                        UserHomeEvent.Message(
                            "${GameTypes.displayName(entity.gameType)} — ${
                                GameFormatters.formatResultLabel(entity, completed, stopped)
                            }"
                        )
                    )
                }
            }

            override fun onConnected(deviceName: String) {
                _uiState.update {
                    it.copy(
                        btStatus = "Conectado a $deviceName — escuchando...",
                        connectButtonLabel = "Desconectar Bluetooth",
                        btConnected = true,
                        lastGame = it.lastGame.copy(
                            recordTime = "Conectado. Juega en el ESP32 para recibir datos."
                        )
                    )
                }
            }

            override fun onDisconnected() {
                _uiState.update {
                    it.copy(
                        btStatus = "Desconectado",
                        connectButtonLabel = "Conectar ESP32 por Bluetooth",
                        btConnected = false
                    )
                }
            }

            override fun onError(message: String) {
                _uiState.update {
                    it.copy(
                        btStatus = "Error: $message",
                        connectButtonLabel = "Conectar ESP32 por Bluetooth",
                        btConnected = false
                    )
                }
                _events.tryEmit(UserHomeEvent.Message(message))
            }
        })
    }

    fun saveManualPacket() {
        val packet = _uiState.value.packetInput.trim()
        val entity = bluetoothManager.parsePacket(packet)
        if (entity == null) {
            _events.tryEmit(
                UserHomeEvent.Message("Formato invalido. Usa S,... (Simón) o T,... (Tarjetas)")
            )
            return
        }
        viewModelScope.launch {
            saveGameLocally(entity, packet)
            _uiState.update { it.copy(packetInput = "") }
        }
    }

    fun saveSyncUrl() {
        val syncUrl = _uiState.value.syncUrl.trim()
        if (syncUrl.isEmpty()) {
            _events.tryEmit(UserHomeEvent.Message("Introduce una URL de sync valida"))
            return
        }
        app.getSharedPreferences(SyncWorker.PREFS_NAME, Application.MODE_PRIVATE)
            .edit()
            .putString(SyncWorker.KEY_SYNC_URL, syncUrl)
            .apply()
        _events.tryEmit(UserHomeEvent.Message("URL de sincronizacion guardada"))
    }

    fun forceSync() {
        val request = OneTimeWorkRequest.Builder(SyncWorker::class.java).build()
        WorkManager.getInstance(app).enqueue(request)
        _events.tryEmit(UserHomeEvent.Message("Sincronizacion solicitada"))
    }

    private suspend fun saveGameLocally(entity: GameEntity, rawPacket: String) {
        entity.userId = userId
        withContext(Dispatchers.IO) {
            db.gameDao().insert(entity)
        }
        showLastRecord(entity, rawPacket)
        loadUserData()
    }

    private fun showLastRecord(game: GameEntity, rawPacket: String) {
        val completed = app.getString(R.string.game_result_completed)
        val stopped = app.getString(R.string.game_result_stopped)
        val extraLabel = if (game.gameType == GameTypes.TARJETAS) "Intentos" else "Nivel max."
        _uiState.update {
            it.copy(
                lastGame = LastGameUi(
                    gameType = GameTypes.displayName(game.gameType),
                    result = GameFormatters.formatResultLabel(game, completed, stopped),
                    recordTime = "Recibido a las ${timeFormat.format(Date(game.playedAtMs))}",
                    hits = game.patternsHit.toString(),
                    misses = game.patternsMissed.toString(),
                    extraLabel = extraLabel,
                    extraValue = game.levelReached.toString(),
                    failDetail = buildLastGameDetail(game),
                    duration = GameFormatters.formatDuration(game.gameDurationMs),
                    rawPacket = rawPacket
                )
            )
        }
    }

    fun loadUserData() {
        viewModelScope.launch {
            val completed = app.getString(R.string.game_result_completed)
            val stopped = app.getString(R.string.game_result_stopped)
            val improving = app.getString(R.string.admin_trend_improving)
            val declining = app.getString(R.string.admin_trend_declining)
            val stable = app.getString(R.string.admin_trend_stable)
            val insufficient = app.getString(R.string.admin_trend_insufficient)

            val snapshot = withContext(Dispatchers.IO) {
                val games = db.gameDao().getResultsByUserId(userId)
                val gamesAsc = db.gameDao().getResultsByUserIdAsc(userId)
                val simonCount = db.gameDao().getGameCountByUserIdAndType(userId, GameTypes.SIMON)
                val tarjetasCount = db.gameDao().getGameCountByUserIdAndType(userId, GameTypes.TARJETAS)
                val hits = db.gameDao().getTotalHitsByUserId(userId)
                val misses = db.gameDao().getTotalMissesByUserId(userId)
                val accuracy = StatsHelper.accuracyPercent(hits, misses)
                val trend = StatsHelper.computeTrend(gamesAsc)
                val rows = games.map {
                    GameFormatters.formatHistoryRowCompact(it, completed, stopped)
                }
                UserHomeLoad(
                    simonCount, tarjetasCount, hits, misses, accuracy, trend, rows, games
                )
            }

            _uiState.update {
                it.copy(
                    simonGames = snapshot.simon,
                    tarjetasGames = snapshot.tarjetas,
                    hits = snapshot.hits,
                    misses = snapshot.misses,
                    accuracyLabel = app.getString(R.string.stats_accuracy, snapshot.accuracy),
                    accuracyPercent = snapshot.accuracy,
                    trendLabel = GameFormatters.trendLabel(
                        snapshot.trend, improving, declining, stable, insufficient
                    ),
                    trendImproving = when (snapshot.trend) {
                        StatsHelper.Trend.IMPROVING -> true
                        StatsHelper.Trend.DECLINING -> false
                        else -> null
                    },
                    historyRows = snapshot.rows,
                    historyHeader = "Historial (${snapshot.games.size} partidas)"
                )
            }
            if (snapshot.games.isNotEmpty()) {
                val first = snapshot.games[0]
                showLastRecord(first, GameFormatters.buildRawPacket(first))
            }
        }
    }

    private fun setupSyncWorker() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val syncRequest = PeriodicWorkRequest.Builder(SyncWorker::class.java, 15, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(app)
            .enqueueUniquePeriodicWork("SyncData", ExistingPeriodicWorkPolicy.KEEP, syncRequest)
    }

    override fun onCleared() {
        bluetoothManager.disconnect()
        super.onCleared()
    }

    private fun buildLastGameDetail(game: GameEntity): String {
        val parts = mutableListOf<String>()
        val fail = GameFormatters.formatFailDetail(game)
        if (fail.isNotEmpty()) parts += fail
        val session = GameFormatters.formatSessionDetail(game)
        if (session.isNotEmpty()) parts += session
        return parts.joinToString("\n")
    }

    private data class UserHomeLoad(
        val simon: Int,
        val tarjetas: Int,
        val hits: Int,
        val misses: Int,
        val accuracy: Float,
        val trend: StatsHelper.Trend,
        val rows: List<String>,
        val games: List<GameEntity>
    )
}
