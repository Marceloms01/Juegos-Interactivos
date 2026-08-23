package com.example.myapplication.ui.admin

import android.app.Application
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.R
import com.example.myapplication.auth.SessionManager
import com.example.myapplication.data.AdminUserDetail
import com.example.myapplication.data.AppDatabase
import com.example.myapplication.data.GameEntity
import com.example.myapplication.data.StatsHelper
import com.example.myapplication.data.UserEntity
import com.example.myapplication.data.UserGameStats
import com.example.myapplication.export.DataExporter
import com.example.myapplication.export.DataImporter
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
import java.util.ArrayList

enum class ExportFormat { CSV, PDF, BOTH }

data class AdminUiState(
    val username: String = "",
    val allDetails: List<AdminUserDetail> = emptyList(),
    val filteredDetails: List<AdminUserDetail> = emptyList(),
    val ageFilter: Int = 0,
    val gameFilter: Int = 0,
    val emptyMessage: String? = null,
    val showLogoutDialog: Boolean = false,
    val showExportDialog: Boolean = false,
    val showImportDialog: Boolean = false,
    val deleteTarget: AdminUserDetail? = null,
    val exportReady: ExportReadyUi? = null
)

data class ExportReadyUi(
    val uris: List<Uri>,
    val mimeType: String,
    val fileNames: List<String>,
    val folderPath: String
)

sealed class AdminEvent {
    data class Message(val text: String) : AdminEvent()
    data object LoggedOut : AdminEvent()
    data class ShareExport(val uris: List<Uri>, val mimeType: String, val title: String) : AdminEvent()
    data class ImportSuccess(val message: String) : AdminEvent()
}

class AdminViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application
    private val sessionManager = SessionManager(application)
    private val db = AppDatabase.getInstance(application)

    private val _uiState = MutableStateFlow(AdminUiState(username = sessionManager.getUsername()))
    val uiState: StateFlow<AdminUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<AdminEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<AdminEvent> = _events.asSharedFlow()

    init {
        loadUserStats()
    }

    fun setAgeFilter(index: Int) {
        applyFilters(ageFilter = index)
    }

    fun setGameFilter(index: Int) {
        applyFilters(gameFilter = index)
    }

    fun showLogoutDialog(show: Boolean) = _uiState.update { it.copy(showLogoutDialog = show) }
    fun showExportDialog(show: Boolean) = _uiState.update { it.copy(showExportDialog = show) }
    fun showImportDialog(show: Boolean) = _uiState.update { it.copy(showImportDialog = show) }
    fun requestDelete(detail: AdminUserDetail?) = _uiState.update { it.copy(deleteTarget = detail) }
    fun dismissExportReady() = _uiState.update { it.copy(exportReady = null) }

    fun confirmLogout() {
        sessionManager.logout()
        _events.tryEmit(AdminEvent.LoggedOut)
    }

    fun loadUserStats() {
        viewModelScope.launch {
            val details = withContext(Dispatchers.IO) {
                val summaries = db.gameDao().getStatsForAllUsers()
                summaries.map { summary ->
                    AdminUserDetail().also { detail ->
                        detail.summary = summary
                        detail.accuracyPercent =
                            StatsHelper.accuracyPercent(summary.totalHits, summary.totalMisses)
                        if (summary.role != UserEntity.ROLE_ADMIN) {
                            val gamesAsc = db.gameDao().getResultsByUserIdAsc(summary.userId)
                            detail.trend = StatsHelper.computeTrend(gamesAsc)
                            detail.gameTypeStats.addAll(
                                db.gameDao().getGameTypeStatsByUserId(summary.userId)
                            )
                            detail.simonLevels.addAll(
                                db.gameDao().getSimonLevelDistribution(summary.userId)
                            )
                            detail.tarjetasLevels.addAll(
                                db.gameDao().getTarjetasLevelDistribution(summary.userId)
                            )
                            SessionAnalytics.fillAdminDetail(detail, gamesAsc)
                        }
                    }
                }
            }
            _uiState.update { it.copy(allDetails = details) }
            applyFilters()
        }
    }

    private fun applyFilters(
        ageFilter: Int = _uiState.value.ageFilter,
        gameFilter: Int = _uiState.value.gameFilter
    ) {
        _uiState.update { state ->
            val filtered = state.allDetails.filter { detail ->
                matchesAgeFilter(detail, ageFilter) && matchesGameFilter(detail, gameFilter)
            }
            val emptyMessage = when {
                filtered.isNotEmpty() -> null
                state.allDetails.isEmpty() -> app.getString(R.string.admin_no_users)
                else -> app.getString(R.string.admin_no_filter_results)
            }
            state.copy(
                ageFilter = ageFilter,
                gameFilter = gameFilter,
                filteredDetails = filtered,
                emptyMessage = emptyMessage
            )
        }
    }

    private fun matchesAgeFilter(detail: AdminUserDetail, ageFilter: Int): Boolean {
        if (ageFilter == 0) return true
        if (detail.summary.role == UserEntity.ROLE_ADMIN) return false
        val age = detail.summary.age
        return when (ageFilter) {
            1 -> age > 0 && age < 8
            2 -> age in 8..12
            3 -> age in 13..17
            4 -> age >= 18
            else -> true
        }
    }

    private fun matchesGameFilter(detail: AdminUserDetail, gameFilter: Int): Boolean {
        if (gameFilter == 0) return true
        if (detail.summary.role == UserEntity.ROLE_ADMIN) return false
        return when (gameFilter) {
            1 -> detail.summary.simonGames > 0
            2 -> detail.summary.tarjetasGames > 0
            else -> true
        }
    }

    fun confirmDeleteUser() {
        val detail = _uiState.value.deleteTarget ?: return
        val summary = detail.summary
        _uiState.update { it.copy(deleteTarget = null) }
        if (summary.userId == sessionManager.userId) {
            _events.tryEmit(AdminEvent.Message(app.getString(R.string.admin_delete_self)))
            return
        }
        viewModelScope.launch {
            val blocked = withContext(Dispatchers.IO) {
                if (summary.role == UserEntity.ROLE_ADMIN && db.userDao().countAdmins() <= 1) {
                    true
                } else {
                    db.gameDao().deleteByUserId(summary.userId)
                    db.userDao().deleteById(summary.userId)
                    false
                }
            }
            if (blocked) {
                _events.emit(AdminEvent.Message(app.getString(R.string.admin_delete_last_admin)))
            } else {
                _events.emit(AdminEvent.Message(app.getString(R.string.admin_delete_success)))
                loadUserStats()
            }
        }
    }

    fun startExport(format: ExportFormat) {
        _uiState.update { it.copy(showExportDialog = false) }
        _events.tryEmit(AdminEvent.Message(app.getString(R.string.export_in_progress)))
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    val allAccounts = db.userDao().getAllUsers()
                    val players = db.gameDao().getStatsForAllUsers()
                    if (allAccounts.isEmpty()) {
                        return@withContext null
                    }
                    val gamesByUser = HashMap<Int, List<GameEntity>>()
                    val trendsByUser = HashMap<Int, StatsHelper.Trend>()
                    val chartsByUser = HashMap<Int, DataExporter.ChartData>()
                    for (player in players) {
                        if (player.role == UserEntity.ROLE_ADMIN) continue
                        val gamesDesc = db.gameDao().getResultsByUserId(player.userId)
                        val gamesAsc = db.gameDao().getResultsByUserIdAsc(player.userId)
                        gamesByUser[player.userId] = gamesDesc
                        trendsByUser[player.userId] = StatsHelper.computeTrend(gamesAsc)
                        val (animalHits, animalMisses) = SessionAnalytics.aggregateTarjetas(gamesAsc)
                        chartsByUser[player.userId] = DataExporter.ChartData(
                            db.gameDao().getGameTypeStatsByUserId(player.userId),
                            db.gameDao().getSimonLevelDistribution(player.userId),
                            db.gameDao().getTarjetasLevelDistribution(player.userId),
                            intArrayOf(),
                            intArrayOf(),
                            animalHits,
                            animalMisses
                        )
                    }
                    val bundle = DataExporter.exportAll(
                        app,
                        sessionManager.username,
                        allAccounts,
                        players,
                        gamesByUser,
                        trendsByUser,
                        chartsByUser
                    )
                    val authority = "${app.packageName}.fileprovider"
                    val uris = ArrayList<Uri>()
                    val fileNames = ArrayList<String>()
                    val mimeType: String
                    when (format) {
                        ExportFormat.CSV -> {
                            uris += FileProvider.getUriForFile(app, authority, bundle.accountsCsv)
                            uris += FileProvider.getUriForFile(app, authority, bundle.summaryCsv)
                            uris += FileProvider.getUriForFile(app, authority, bundle.gamesCsv)
                            uris += FileProvider.getUriForFile(app, authority, bundle.chartsCsv)
                            fileNames += bundle.accountsCsv.name
                            fileNames += bundle.summaryCsv.name
                            fileNames += bundle.gamesCsv.name
                            fileNames += bundle.chartsCsv.name
                            bundle.pdf.delete()
                            mimeType = "text/csv"
                        }
                        ExportFormat.PDF -> {
                            bundle.accountsCsv.delete()
                            bundle.summaryCsv.delete()
                            bundle.gamesCsv.delete()
                            bundle.chartsCsv.delete()
                            uris += FileProvider.getUriForFile(app, authority, bundle.pdf)
                            fileNames += bundle.pdf.name
                            mimeType = "application/pdf"
                        }
                        ExportFormat.BOTH -> {
                            uris += FileProvider.getUriForFile(app, authority, bundle.accountsCsv)
                            uris += FileProvider.getUriForFile(app, authority, bundle.summaryCsv)
                            uris += FileProvider.getUriForFile(app, authority, bundle.gamesCsv)
                            uris += FileProvider.getUriForFile(app, authority, bundle.chartsCsv)
                            uris += FileProvider.getUriForFile(app, authority, bundle.pdf)
                            fileNames += bundle.accountsCsv.name
                            fileNames += bundle.summaryCsv.name
                            fileNames += bundle.gamesCsv.name
                            fileNames += bundle.chartsCsv.name
                            fileNames += bundle.pdf.name
                            mimeType = "*/*"
                        }
                    }
                    ExportReadyUi(
                        uris = uris,
                        mimeType = mimeType,
                        fileNames = fileNames,
                        folderPath = DataExporter.getExportDirectory(app).absolutePath
                    )
                }
                if (result == null) {
                    _events.emit(AdminEvent.Message(app.getString(R.string.export_no_players)))
                } else {
                    _uiState.update { it.copy(exportReady = result) }
                }
            } catch (e: Exception) {
                _events.emit(
                    AdminEvent.Message(
                        app.getString(R.string.export_error, e.message ?: "error")
                    )
                )
            }
        }
    }

    fun shareExport() {
        val ready = _uiState.value.exportReady ?: return
        _uiState.update { it.copy(exportReady = null) }
        _events.tryEmit(
            AdminEvent.ShareExport(
                uris = ready.uris,
                mimeType = ready.mimeType,
                title = app.getString(R.string.export_share_title)
            )
        )
    }

    fun importCsv(uri: Uri) {
        _uiState.update { it.copy(showImportDialog = false) }
        _events.tryEmit(AdminEvent.Message(app.getString(R.string.import_in_progress)))
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    DataImporter.importCsv(app, uri)
                }
                _events.emit(AdminEvent.ImportSuccess(result.message))
                loadUserStats()
            } catch (e: Exception) {
                _events.emit(
                    AdminEvent.Message(
                        app.getString(R.string.import_error, e.message ?: "error")
                    )
                )
            }
        }
    }
}
