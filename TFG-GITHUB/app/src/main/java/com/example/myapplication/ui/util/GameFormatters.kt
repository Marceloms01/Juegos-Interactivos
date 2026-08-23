package com.example.myapplication.ui.util

import androidx.compose.ui.graphics.Color
import com.example.myapplication.data.GameEntity
import com.example.myapplication.data.GameTypeStats
import com.example.myapplication.data.GameTypes
import com.example.myapplication.data.LevelDistribution
import com.example.myapplication.data.StatsHelper
import com.example.myapplication.ui.components.BarItem
import com.example.myapplication.ui.theme.ErrorRed
import com.example.myapplication.ui.theme.SuccessGreen
import com.example.myapplication.ui.theme.TrendNeutral
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object GameFormatters {
    private val colorNames = arrayOf("Rojo", "Verde", "Azul", "Amarillo", "Blanco")
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    private val dateTimeFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

    fun colorName(index: Int): String =
        if (index in colorNames.indices) colorNames[index] else "?"

    fun formatDuration(durationMs: Long): String {
        val totalSeconds = durationMs / 1000
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return if (minutes > 0) "$minutes min $seconds s" else "$seconds s"
    }

    fun formatResultLabel(game: GameEntity, completedLabel: String, stoppedLabel: String): String =
        if (game.completed == 1) completedLabel else stoppedLabel

    fun formatFailDetail(game: GameEntity, accented: Boolean = false): String {
        if (game.gameType != GameTypes.SIMON || game.expectedColor < 0) return ""
        val prefix = if (accented) "Último fallo" else "Ultimo fallo"
        return if (game.pressedColor < 0) {
            "$prefix: esperaba ${colorName(game.expectedColor)} (tiempo agotado)"
        } else {
            "$prefix: esperaba ${colorName(game.expectedColor)}, pulsaste ${colorName(game.pressedColor)}"
        }
    }

    fun formatHistoryRowCompact(
        game: GameEntity,
        completedLabel: String,
        stoppedLabel: String
    ): String {
        var row = "${timeFormat.format(Date(game.playedAtMs))} | ${GameTypes.displayName(game.gameType)}" +
            " | ${formatResultLabel(game, completedLabel, stoppedLabel)}" +
            " | Aciertos: ${game.patternsHit} | Fallos: ${game.patternsMissed}"
        row += if (game.gameType == GameTypes.TARJETAS) {
            " | Intentos: ${game.levelReached}"
        } else {
            " | Nivel max.: ${game.levelReached}"
        }
        row += " | ${formatDuration(game.gameDurationMs)}"
        val fail = formatFailDetail(game)
        if (fail.isNotEmpty()) row += " | $fail"
        val sessionExtra = formatSessionDetail(game).replace('\n', ' ')
        if (sessionExtra.isNotEmpty()) row += " | $sessionExtra"
        return row
    }

    fun formatHistoryRowDetail(
        game: GameEntity,
        completedLabel: String,
        stoppedLabel: String
    ): String {
        var row = "${dateTimeFormat.format(Date(game.playedAtMs))}  ·  ${GameTypes.displayName(game.gameType)}" +
            "  ·  ${formatResultLabel(game, completedLabel, stoppedLabel)}" +
            "\nAciertos: ${game.patternsHit}  ·  Fallos: ${game.patternsMissed}"
        row += if (game.gameType == GameTypes.TARJETAS) {
            "  ·  Intentos: ${game.levelReached}"
        } else {
            "  ·  Nivel max.: ${game.levelReached}"
        }
        val fail = formatFailDetail(game, accented = true)
        if (fail.isNotEmpty()) row += "\n$fail"
        val sessionExtra = formatSessionDetail(game)
        if (sessionExtra.isNotEmpty()) row += "\n$sessionExtra"
        return row
    }

    fun formatSessionDetail(game: GameEntity): String =
        when (game.gameType) {
            GameTypes.SIMON -> SessionAnalytics.formatSimonHistory(game.sessionDetail)
            GameTypes.TARJETAS -> SessionAnalytics.formatTarjetasHistory(game.sessionDetail)
            else -> ""
        }

    fun buildRawPacket(game: GameEntity): String {
        val base = if (game.gameType == GameTypes.TARJETAS) {
            "T,${game.gameDurationMs},${game.patternsHit},${game.patternsMissed},${game.levelReached},${game.completed}"
        } else {
            "S,${game.gameDurationMs},${game.patternsHit},${game.patternsMissed},${game.levelReached},${game.completed},${game.expectedColor},${game.pressedColor}"
        }
        return if (game.sessionDetail.isNotBlank()) "$base|${game.sessionDetail}" else base
    }

    fun trendLabel(
        trend: StatsHelper.Trend,
        improving: String,
        declining: String,
        stable: String,
        insufficient: String
    ): String = when (trend) {
        StatsHelper.Trend.IMPROVING -> improving
        StatsHelper.Trend.DECLINING -> declining
        StatsHelper.Trend.STABLE -> stable
        else -> insufficient
    }

    fun trendColor(trend: StatsHelper.Trend): Color = when (trend) {
        StatsHelper.Trend.IMPROVING -> SuccessGreen
        StatsHelper.Trend.DECLINING -> ErrorRed
        else -> TrendNeutral
    }

    fun hitsChartBars(
        stats: GameTypeStats,
        hitsLabel: String,
        missesLabel: String
    ): List<BarItem> = listOf(
        BarItem(hitsLabel, stats.hits.toFloat(), SuccessGreen),
        BarItem(missesLabel, stats.misses.toFloat(), ErrorRed)
    )

    fun simonLevelsBars(
        levels: List<LevelDistribution>,
        stuckLabel: (Int) -> String,
        passedLabel: (Int) -> String
    ): List<BarItem> {
        val bars = mutableListOf<BarItem>()
        for (level in levels) {
            val stuck = level.gameCount - level.completedCount
            if (stuck > 0) {
                bars += BarItem(stuckLabel(level.levelReached), stuck.toFloat(), ErrorRed)
            }
            if (level.completedCount > 0) {
                bars += BarItem(passedLabel(level.levelReached), level.completedCount.toFloat(), SuccessGreen)
            }
        }
        return bars
    }

    fun tarjetasLevelsBars(
        levels: List<LevelDistribution>,
        attemptsLabel: (Int) -> String,
        stopped: String,
        completed: String
    ): List<BarItem> {
        val bars = mutableListOf<BarItem>()
        for (level in levels) {
            val stuck = level.gameCount - level.completedCount
            val base = attemptsLabel(level.levelReached)
            if (stuck > 0) {
                bars += BarItem("$base $stopped", stuck.toFloat(), ErrorRed)
            }
            if (level.completedCount > 0) {
                bars += BarItem("$base $completed", level.completedCount.toFloat(), SuccessGreen)
            }
        }
        return bars
    }

    fun simonColorBars(hits: IntArray, misses: IntArray): List<BarItem> {
        val bars = mutableListOf<BarItem>()
        for (i in colorNames.indices) {
            val h = hits.getOrElse(i) { 0 }
            val m = misses.getOrElse(i) { 0 }
            if (h > 0) {
                bars += BarItem("${colorNames[i]} ✓", h.toFloat(), SuccessGreen)
            }
            if (m > 0) {
                bars += BarItem("${colorNames[i]} ✗", m.toFloat(), ErrorRed)
            }
        }
        return bars
    }

    fun tarjetasAnimalBars(hits: IntArray, misses: IntArray): List<BarItem> {
        val bars = mutableListOf<BarItem>()
        for (i in SessionAnalytics.ANIMAL_NAMES.indices) {
            val h = hits.getOrElse(i) { 0 }
            val m = misses.getOrElse(i) { 0 }
            val name = SessionAnalytics.ANIMAL_NAMES[i]
            if (h > 0) {
                bars += BarItem("$name ✓", h.toFloat(), SuccessGreen)
            }
            if (m > 0) {
                bars += BarItem("$name ✗", m.toFloat(), ErrorRed)
            }
        }
        return bars
    }

    fun findTypeStats(stats: List<GameTypeStats>, gameType: String): GameTypeStats {
        return stats.firstOrNull { it.gameType == gameType } ?: GameTypeStats().apply {
            this.gameType = gameType
            hits = 0
            misses = 0
        }
    }
}
