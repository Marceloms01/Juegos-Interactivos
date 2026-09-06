package com.example.myapplication.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.ui.theme.Fog
import com.example.myapplication.ui.theme.FogMuted
import com.example.myapplication.ui.theme.GlowTeal
import com.example.myapplication.ui.theme.Night
import com.example.myapplication.ui.theme.SuccessGreen

@Composable
fun simonFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = GlowTeal,
    unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
    focusedLabelColor = GlowTeal,
    unfocusedLabelColor = FogMuted,
    cursorColor = GlowTeal,
    focusedTextColor = Fog,
    unfocusedTextColor = Fog,
    focusedContainerColor = Color.White.copy(alpha = 0.05f),
    unfocusedContainerColor = Color.White.copy(alpha = 0.04f),
    focusedTrailingIconColor = GlowTeal,
    unfocusedTrailingIconColor = FogMuted
)

@Composable
fun SoftCard(
    modifier: Modifier = Modifier,
    tint: Color = Color.White.copy(alpha = 0.07f),
    content: @Composable BoxScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = tint),
        elevation = CardDefaults.cardElevation(0.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
    ) {
        Box(modifier = Modifier.padding(20.dp), content = content)
    }
}

@Composable
fun PressScaleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 520f),
        label = "btnScale"
    )
    val infinite = rememberInfiniteTransition(label = "btnGlow")
    val glow by infinite.animateFloat(
        0.55f, 1f,
        infiniteRepeatable(tween(1400), RepeatMode.Reverse),
        label = "glow"
    )
    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = source,
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                shadowElevation = if (enabled) 18f * glow else 0f
            },
        shape = RoundedCornerShape(20.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = GlowTeal,
            contentColor = Night,
            disabledContainerColor = GlowTeal.copy(alpha = 0.35f)
        )
    ) {
        content()
    }
}

@Composable
fun StatTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
    numeric: Int? = null
) {
    val shown by animateIntAsState(
        targetValue = numeric ?: 0,
        animationSpec = tween(1000, easing = FastOutSlowInEasing),
        label = "count_$label"
    )
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(accent.copy(alpha = 0.14f))
            .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(22.dp))
            .padding(vertical = 16.dp, horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = if (numeric != null) shown.toString() else value,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Black,
            color = accent
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = FogMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun BtStatusBanner(
    status: String,
    connected: Boolean,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "bt")
    val glow by infinite.animateFloat(
        0.35f, 1f,
        infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "btGlow"
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                if (connected) SuccessGreen.copy(alpha = 0.16f)
                else Color.White.copy(alpha = 0.06f)
            )
            .border(
                1.dp,
                if (connected) SuccessGreen.copy(alpha = 0.45f * glow) else Color.White.copy(alpha = 0.1f),
                RoundedCornerShape(22.dp)
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .graphicsLayer { alpha = if (connected) glow else 1f }
                .background(if (connected) SuccessGreen else Color(0xFF6B7A78), CircleShape)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = "Bluetooth · $status",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = Fog
        )
    }
}

@Composable
fun MonospacePacket(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black.copy(alpha = 0.35f))
            .padding(8.dp),
        style = MaterialTheme.typography.bodySmall.copy(
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp
        ),
        color = GlowTeal.copy(alpha = 0.9f)
    )
}
