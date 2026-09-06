package com.example.myapplication.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.myapplication.R
import com.example.myapplication.ui.theme.DeepTeal
import com.example.myapplication.ui.theme.GlowTeal
import com.example.myapplication.ui.theme.Night
import com.example.myapplication.ui.theme.SimonBlue
import com.example.myapplication.ui.theme.SimonGreen
import com.example.myapplication.ui.theme.SimonRed
import com.example.myapplication.ui.theme.SimonYellow
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SimonPad(modifier: Modifier = Modifier, size: Dp = 168.dp, animate: Boolean = true) {
    val infinite = rememberInfiniteTransition(label = "pad")
    val tick by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "tick"
    )
    val spin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spin"
    )
    val breath by infinite.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath"
    )
    val colors = listOf(SimonGreen, SimonRed, SimonYellow, SimonBlue)
    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = if (animate) breath else 1f
                scaleY = if (animate) breath else 1f
            }
    ) {
        val pad = size.toPx()
        val gap = pad * 0.028f
        val inner = pad * 0.17f
        val center = Offset(pad / 2f, pad / 2f)
        drawCircle(
            brush = Brush.radialGradient(
                listOf(GlowTeal.copy(alpha = 0.28f), Color.Transparent),
                center = center,
                radius = pad * 0.62f
            ),
            radius = pad * 0.62f,
            center = center
        )
        colors.forEachIndexed { i, color ->
            val active = if (animate) {
                val phase = tick.toInt() % 4
                if (i == phase) 1f else 0.42f
            } else 0.85f
            drawArc(
                color = color.copy(alpha = active),
                startAngle = i * 90f + 3f,
                sweepAngle = 84f,
                useCenter = true,
                size = Size(pad, pad)
            )
        }
        drawCircle(color = Night, radius = inner)
        drawCircle(
            brush = Brush.radialGradient(listOf(GlowTeal, DeepTeal)),
            radius = inner * 0.48f
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.35f),
            radius = pad / 2f - gap,
            style = Stroke(width = gap, cap = StrokeCap.Round)
        )
        if (animate) {
            val orbitR = pad * 0.48f
            val dots = listOf(SimonRed, SimonGreen, SimonBlue, SimonYellow)
            dots.forEachIndexed { i, color ->
                val a = Math.toRadians((spin + i * 90.0))
                drawCircle(
                    color = color,
                    radius = pad * 0.028f,
                    center = Offset(
                        center.x + cos(a).toFloat() * orbitR,
                        center.y + sin(a).toFloat() * orbitR
                    )
                )
            }
        }
    }
}

private data class AnimalFlash(
    val name: String,
    @DrawableRes val image: Int
)

private val gameAnimals = listOf(
    AnimalFlash("Perro", R.drawable.animal_perro),
    AnimalFlash("Vaca", R.drawable.animal_vaca),
    AnimalFlash("Rana", R.drawable.animal_rana),
    AnimalFlash("Gallo", R.drawable.animal_gallo),
    AnimalFlash("Gato", R.drawable.animal_gato)
)

@Composable
fun AnimalCardPad(
    modifier: Modifier = Modifier,
    size: Dp = 108.dp,
    animate: Boolean = true
) {
    var index by remember { mutableIntStateOf(0) }
    val infinite = rememberInfiniteTransition(label = "animalCard")
    val breath by infinite.animateFloat(
        initialValue = 0.97f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "animalBreath"
    )
    val glow by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "animalGlow"
    )

    LaunchedEffect(animate) {
        if (!animate) return@LaunchedEffect
        var current = 0
        while (true) {
            delay(1800)
            var next = current
            while (next == current) {
                next = gameAnimals.indices.random()
            }
            current = next
            index = next
        }
    }

    val animal = gameAnimals[index]
    Box(
        modifier = modifier
            .size(width = size * 0.78f, height = size)
            .graphicsLayer {
                if (animate) {
                    scaleX = breath
                    scaleY = breath
                }
            }
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFFFF6E8), Color(0xFFE8F4F1))
                )
            )
            .border(
                width = 2.dp,
                color = GlowTeal.copy(alpha = if (animate) glow else 0.55f),
                shape = RoundedCornerShape(18.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .padding(10.dp)
                .fillMaxSize()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.55f)),
            contentAlignment = Alignment.Center
        ) {
            Crossfade(
                targetState = animal,
                animationSpec = tween(420),
                label = "animalFace"
            ) { shown ->
                Image(
                    painter = painterResource(shown.image),
                    contentDescription = shown.name,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(4.dp),
                    contentScale = ContentScale.Fit
                )
            }
        }
    }
}

@Composable
fun SimonDots(modifier: Modifier = Modifier) {
    val infinite = rememberInfiniteTransition(label = "dots")
    val tick by infinite.animateFloat(
        0f, 4f,
        infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
        label = "dotTick"
    )
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf(SimonRed, SimonGreen, SimonBlue, SimonYellow).forEachIndexed { i, color ->
            val active = (tick.toInt() % 4) == i
            val scale by animateFloatAsState(
                targetValue = if (active) 1.45f else 1f,
                animationSpec = spring(dampingRatio = 0.42f),
                label = "dot$i"
            )
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .graphicsLayer { scaleX = scale; scaleY = scale }
                    .background(color.copy(alpha = if (active) 1f else 0.35f), CircleShape)
            )
        }
    }
}
