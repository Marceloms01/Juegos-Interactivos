package com.example.myapplication.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.ui.theme.Fog
import com.example.myapplication.ui.theme.FogMuted
import com.example.myapplication.ui.theme.GlowTeal
import com.example.myapplication.ui.theme.SimonBlue
import kotlin.math.roundToInt

data class BarItem(
    val label: String,
    val value: Float,
    val color: Color
)

@Composable
fun AccuracyRing(
    percent: Float,
    modifier: Modifier = Modifier,
    size: Dp = 148.dp,
    showCaption: Boolean = true
) {
    val fraction by animateFloatAsState(
        targetValue = (percent / 100f).coerceIn(0f, 1f),
        animationSpec = tween(1400, easing = FastOutSlowInEasing),
        label = "ring"
    )
    val shown by animateIntAsState(
        targetValue = percent.roundToInt().coerceIn(0, 100),
        animationSpec = tween(1100),
        label = "ringNum"
    )
    val infinite = rememberInfiniteTransition(label = "ringSpin")
    val spin by infinite.animateFloat(
        0f, 360f,
        infiniteRepeatable(tween(8000, easing = LinearEasing), RepeatMode.Restart),
        label = "spin"
    )
    val percentSize = (size.value * 0.22f).sp
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(size),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = (size.toPx() * 0.09f).coerceIn(8.dp.toPx(), 12.dp.toPx())
                val inset = stroke / 2f + 2.dp.toPx()
                val arcSize = Size(this.size.width - inset * 2f, this.size.height - inset * 2f)
                val topLeft = Offset(inset, inset)
                drawArc(
                    color = Color.White.copy(alpha = 0.08f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
                drawArc(
                    brush = Brush.sweepGradient(listOf(GlowTeal, SimonBlue, GlowTeal)),
                    startAngle = -90f + spin * 0.04f,
                    sweepAngle = 360f * fraction,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
            }
            Text(
                text = "$shown%",
                fontSize = percentSize,
                fontWeight = FontWeight.Black,
                color = Fog,
                maxLines = 1,
                softWrap = false
            )
        }
        if (showCaption) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Precisión",
                style = MaterialTheme.typography.labelLarge,
                color = GlowTeal
            )
        }
    }
}

@Composable
fun SimpleBarChart(
    title: String,
    items: List<BarItem>,
    modifier: Modifier = Modifier
) {
    val maxValue = items.maxOfOrNull { it.value }?.coerceAtLeast(1f) ?: 1f
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Fog
        )
        Spacer(Modifier.height(12.dp))
        if (items.isEmpty()) {
            Text(
                text = "Sin datos",
                style = MaterialTheme.typography.bodyMedium,
                color = FogMuted
            )
        } else {
            items.forEachIndexed { index, item ->
                val fraction by animateFloatAsState(
                    targetValue = (item.value / maxValue).coerceIn(0f, 1f),
                    animationSpec = tween(900 + index * 90, easing = FastOutSlowInEasing),
                    label = "bar_${item.label}"
                )
                Text(
                    text = "${item.label}  (${if (item.value % 1f == 0f) item.value.toInt() else item.value})",
                    style = MaterialTheme.typography.bodySmall,
                    color = FogMuted
                )
                Spacer(Modifier.height(6.dp))
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                ) {
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.08f),
                        size = Size(size.width, size.height),
                        cornerRadius = CornerRadius(14f, 14f)
                    )
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            listOf(item.color.copy(alpha = 0.55f), item.color)
                        ),
                        size = Size(size.width * fraction, size.height),
                        cornerRadius = CornerRadius(14f, 14f)
                    )
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}
