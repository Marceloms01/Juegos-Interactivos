package com.example.myapplication.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.SimonLevelAggregate
import com.example.myapplication.data.SimonLevelRecord
import com.example.myapplication.ui.theme.ErrorRed
import com.example.myapplication.ui.theme.Fog
import com.example.myapplication.ui.theme.FogMuted
import com.example.myapplication.ui.theme.SimonBlue
import com.example.myapplication.ui.theme.SimonGreen
import com.example.myapplication.ui.theme.SimonRed
import com.example.myapplication.ui.theme.SimonYellow
import com.example.myapplication.ui.theme.SuccessGreen
import com.example.myapplication.ui.util.GameFormatters

private fun simonChipColor(index: Int): Color = when (index) {
    0 -> SimonRed
    1 -> SimonGreen
    2 -> SimonBlue
    3 -> SimonYellow
    else -> Color.White.copy(alpha = 0.85f)
}

@Composable
fun SimonColorSequence(
    sequence: List<Int>,
    modifier: Modifier = Modifier,
    highlightFailIndex: Int = -1
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        sequence.forEachIndexed { index, colorIndex ->
            if (index > 0) {
                Text("→", color = FogMuted)
            }
            val chipColor = simonChipColor(colorIndex)
            val isFail = index == highlightFailIndex
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (isFail) ErrorRed.copy(alpha = 0.25f)
                        else chipColor.copy(alpha = 0.18f)
                    )
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(chipColor)
                    )
                    Text(
                        text = GameFormatters.colorName(colorIndex),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isFail) ErrorRed else Fog,
                        fontWeight = if (isFail) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SimonTherapyLevelCard(
    record: SimonLevelRecord,
    modifier: Modifier = Modifier
) {
    val failIndex = if (record.failExpected >= 0) {
        record.sequence.indexOf(record.failExpected).takeIf { it >= 0 }
            ?: (record.sequence.size - 1).coerceAtLeast(0)
    } else {
        -1
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .padding(12.dp)
    ) {
        Text(
            text = "Nivel ${record.level}",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = Fog
        )
        Spacer(Modifier.height(6.dp))
        Text("Secuencia", style = MaterialTheme.typography.labelMedium, color = FogMuted)
        Spacer(Modifier.height(4.dp))
        SimonColorSequence(
            sequence = record.sequence,
            highlightFailIndex = if (record.completed) -1 else failIndex
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Intentos en este nivel: ${record.attempts}",
            style = MaterialTheme.typography.bodyMedium,
            color = Fog
        )
        when {
            record.completed -> Text(
                text = "Resultado: superado",
                color = SuccessGreen,
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.bodyMedium
            )
            record.failExpected >= 0 -> {
                val expected = GameFormatters.colorName(record.failExpected)
                val detail = if (record.failPressed < 0) {
                    "Falló en $expected (tiempo agotado)"
                } else {
                    "Falló en $expected (pulsó ${GameFormatters.colorName(record.failPressed)})"
                }
                Text(
                    text = detail,
                    color = ErrorRed,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Composable
fun SimonTherapyAggregateCard(
    aggregate: SimonLevelAggregate,
    modifier: Modifier = Modifier
) {
    var topFailColor = -1
    var topFailCount = 0
    for (i in aggregate.failByColor.indices) {
        if (aggregate.failByColor[i] > topFailCount) {
            topFailCount = aggregate.failByColor[i]
            topFailColor = i
        }
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .padding(12.dp)
    ) {
        Text(
            text = "Nivel ${aggregate.level}",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = Fog
        )
        Spacer(Modifier.height(6.dp))
        if (aggregate.exampleSequence.isNotEmpty()) {
            Text("Secuencia de referencia", style = MaterialTheme.typography.labelMedium, color = FogMuted)
            Spacer(Modifier.height(4.dp))
            SimonColorSequence(sequence = aggregate.exampleSequence)
            Spacer(Modifier.height(8.dp))
        }
        Text(
            text = "Intentos totales: ${aggregate.totalAttempts} (en ${aggregate.gamesReached} partidas)",
            style = MaterialTheme.typography.bodyMedium,
            color = Fog
        )
        Text(
            text = "Niveles superados: ${aggregate.completedSessions} de ${aggregate.gamesReached}",
            style = MaterialTheme.typography.bodyMedium,
            color = Fog
        )
        if (topFailColor >= 0) {
            Text(
                text = "Color con más fallos: ${GameFormatters.colorName(topFailColor)} ($topFailCount)",
                style = MaterialTheme.typography.bodyMedium,
                color = ErrorRed,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun SimonTherapyReport(
    title: String,
    sessionLevels: List<SimonLevelRecord>,
    aggregateLevels: List<SimonLevelAggregate>,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Fog
        )
        Spacer(Modifier.height(12.dp))
        if (sessionLevels.isNotEmpty()) {
            sessionLevels.forEach { record ->
                SimonTherapyLevelCard(record = record)
                Spacer(Modifier.height(8.dp))
            }
        } else if (aggregateLevels.isNotEmpty()) {
            aggregateLevels.forEach { aggregate ->
                SimonTherapyAggregateCard(aggregate = aggregate)
                Spacer(Modifier.height(8.dp))
            }
        } else {
            Text("Sin datos por nivel", style = MaterialTheme.typography.bodyMedium, color = FogMuted)
        }
    }
}
