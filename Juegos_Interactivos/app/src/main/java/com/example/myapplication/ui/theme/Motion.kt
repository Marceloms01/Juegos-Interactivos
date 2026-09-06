package com.example.myapplication.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically

object Motion {
    val enter = fadeIn(tween(480)) +
        slideInVertically(tween(560)) { it / 4 } +
        scaleIn(initialScale = 0.88f, animationSpec = tween(520))

    val exit = fadeOut(tween(220)) + slideOutVertically(tween(240)) { it / 8 }

    fun <T> snappy() = spring<T>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    fun staggerMs(index: Int) = 90L * index.coerceAtLeast(0)
}
