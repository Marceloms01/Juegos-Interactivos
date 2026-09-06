package com.example.myapplication.ui.util

import com.example.myapplication.data.AdminUserDetail
import com.example.myapplication.data.GameEntity
import com.example.myapplication.data.GameTypes
import com.example.myapplication.data.SimonLevelAggregate
import com.example.myapplication.data.SimonLevelRecord

object SessionAnalytics {
    val ANIMAL_NAMES = arrayOf("Perro", "Vaca", "Rana", "Gallo", "Gato")
    private const val COUNT = 5
    private const val MAX_SIMON_LEVEL = 4

    data class SimonSession(
        val levels: List<SimonLevelRecord> = emptyList()
    )

    data class TarjetasSession(
        val animalHits: IntArray = IntArray(COUNT),
        val animalMisses: IntArray = IntArray(COUNT),
        val lastFailAnimal: Int = -1,
        val lastWrongCard: Int = -1
    )

    fun parseSimonDetail(detail: String): SimonSession {
        if (detail.isBlank()) return SimonSession()
        var levels = emptyList<SimonLevelRecord>()
        for (part in detail.split('|')) {
            val eq = part.indexOf('=')
            if (eq <= 0) continue
            val key = part.substring(0, eq).trim()
            val value = part.substring(eq + 1).trim()
            when (key) {
                "LD" -> levels = parseLevelRecords(value)
                "SEQ" -> if (levels.isEmpty()) {
                    levels = value.split('/').mapIndexed { index, seq ->
                        SimonLevelRecord().apply {
                            level = index + 1
                            sequence.addAll(seqToColors(seq))
                        }
                    }
                }
            }
        }
        return SimonSession(levels)
    }

    private fun parseLevelRecords(raw: String): List<SimonLevelRecord> {
        if (raw.isBlank()) return emptyList()
        return raw.split(';').mapNotNull { chunk ->
            val fields = chunk.split(',')
            if (fields.size < 6) return@mapNotNull null
            val levelNum = fields[0].trim().toIntOrNull() ?: return@mapNotNull null
            SimonLevelRecord().apply {
                level = levelNum
                sequence.addAll(seqToColors(fields[1].trim()))
                attempts = fields[2].trim().toIntOrNull() ?: 0
                failExpected = fields[3].trim().toIntOrNull() ?: -1
                failPressed = fields[4].trim().toIntOrNull() ?: -1
                completed = (fields[5].trim().toIntOrNull() ?: 0) == 1
            }
        }.sortedBy { it.level }
    }

    private fun seqToColors(seq: String): List<Int> =
        seq.mapNotNull { ch -> ch.digitToIntOrNull() }

    fun parseTarjetasDetail(detail: String): TarjetasSession {
        if (detail.isBlank()) return TarjetasSession()
        val hits = IntArray(COUNT)
        val misses = IntArray(COUNT)
        var lastFail = -1
        var lastWrong = -1
        for (part in detail.split('|')) {
            val eq = part.indexOf('=')
            if (eq <= 0) continue
            val key = part.substring(0, eq).trim()
            val value = part.substring(eq + 1).trim()
            when (key) {
                "AH" -> fillCounts(value, hits)
                "AM" -> fillCounts(value, misses)
                "WF" -> lastFail = value.toIntOrNull() ?: -1
                "WC" -> lastWrong = value.toIntOrNull() ?: -1
            }
        }
        return TarjetasSession(hits, misses, lastFail, lastWrong)
    }

    fun aggregateSimonLevels(games: List<GameEntity>): List<SimonLevelAggregate> {
        val attempts = IntArray(MAX_SIMON_LEVEL)
        val gamesReached = IntArray(MAX_SIMON_LEVEL)
        val completed = IntArray(MAX_SIMON_LEVEL)
        val failByColor = Array(MAX_SIMON_LEVEL) { IntArray(COUNT) }
        val exampleSeq = Array(MAX_SIMON_LEVEL) { emptyList<Int>() }

        for (game in games) {
            if (game.gameType != GameTypes.SIMON) continue
            for (record in parseSimonDetail(game.sessionDetail).levels) {
                val idx = record.level - 1
                if (idx !in 0 until MAX_SIMON_LEVEL) continue
                attempts[idx] += record.attempts
                gamesReached[idx]++
                if (record.completed) completed[idx]++
                if (record.failExpected in 0 until COUNT) {
                    failByColor[idx][record.failExpected]++
                }
                if (record.sequence.isNotEmpty()) {
                    exampleSeq[idx] = record.sequence
                }
            }
        }

        return (1..MAX_SIMON_LEVEL).mapNotNull { level ->
            val idx = level - 1
            if (gamesReached[idx] == 0) return@mapNotNull null
            SimonLevelAggregate().apply {
                this.level = level
                totalAttempts = attempts[idx]
                this.gamesReached = gamesReached[idx]
                completedSessions = completed[idx]
                for (i in 0 until COUNT) {
                    this.failByColor[i] = failByColor[idx][i]
                }
                exampleSequence.addAll(exampleSeq[idx])
            }
        }
    }

    fun aggregateTarjetas(games: List<GameEntity>): Pair<IntArray, IntArray> {
        val hits = IntArray(COUNT)
        val misses = IntArray(COUNT)
        for (game in games) {
            if (game.gameType != GameTypes.TARJETAS) continue
            val parsed = parseTarjetasDetail(game.sessionDetail)
            for (i in 0 until COUNT) {
                hits[i] += parsed.animalHits.getOrElse(i) { 0 }
                misses[i] += parsed.animalMisses.getOrElse(i) { 0 }
            }
        }
        return hits to misses
    }

    fun fillAdminDetail(detail: AdminUserDetail, games: List<GameEntity>) {
        detail.simonLevelAggregates.clear()
        detail.simonLevelAggregates.addAll(aggregateSimonLevels(games))
        val (animalHits, animalMisses) = aggregateTarjetas(games)
        for (i in 0 until COUNT) {
            detail.tarjetasAnimalHits[i] = animalHits[i]
            detail.tarjetasAnimalMisses[i] = animalMisses[i]
        }
    }

    fun formatSimonHistory(detail: String): String {
        val parsed = parseSimonDetail(detail)
        if (parsed.levels.isEmpty()) return ""
        return parsed.levels.joinToString("\n") { formatLevelLine(it) }
    }

    fun formatLevelLine(record: SimonLevelRecord): String {
        val seqText = record.sequence.joinToString(" → ") { GameFormatters.colorName(it) }
        val attemptsText = "Intentos: ${record.attempts}"
        val outcome = when {
            record.completed && record.failExpected < 0 -> "Superado"
            record.completed -> "Superado · $attemptsText"
            record.failExpected >= 0 -> {
                val expected = GameFormatters.colorName(record.failExpected)
                if (record.failPressed < 0) {
                    "Falló en $expected (tiempo agotado) · $attemptsText"
                } else {
                    val pressed = GameFormatters.colorName(record.failPressed)
                    "Falló en $expected (pulsó $pressed) · $attemptsText"
                }
            }
            else -> attemptsText
        }
        return "Nivel ${record.level}: $seqText · $outcome"
    }

    fun formatTarjetasHistory(detail: String): String {
        val parsed = parseTarjetasDetail(detail)
        if (parsed.animalHits.all { it == 0 } &&
            parsed.animalMisses.all { it == 0 } &&
            parsed.lastFailAnimal < 0
        ) {
            return ""
        }
        val lines = mutableListOf<String>()
        val animalParts = mutableListOf<String>()
        for (i in 0 until COUNT) {
            val h = parsed.animalHits[i]
            val m = parsed.animalMisses[i]
            if (h > 0 || m > 0) {
                animalParts += "${ANIMAL_NAMES[i]} ($h aciertos, $m fallos)"
            }
        }
        if (animalParts.isNotEmpty()) {
            lines += "Por animal: ${animalParts.joinToString(", ")}"
        }
        if (parsed.lastFailAnimal in ANIMAL_NAMES.indices) {
            var failLine = "Último fallo: esperaba ${ANIMAL_NAMES[parsed.lastFailAnimal]}"
            if (parsed.lastWrongCard in ANIMAL_NAMES.indices) {
                failLine += ", pasó ${ANIMAL_NAMES[parsed.lastWrongCard]}"
            }
            lines += failLine
        }
        return lines.joinToString("\n")
    }

    private fun fillCounts(csv: String, target: IntArray) {
        val parts = csv.split(',')
        for (i in parts.indices) {
            if (i >= target.size) break
            target[i] = parts[i].trim().toIntOrNull() ?: 0
        }
    }
}
