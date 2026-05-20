package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke

@Composable
fun CrtOverlay(
    modifier: Modifier = Modifier,
    scanlineOpacity: Float = 0.08f,
    flickerEnabled: Boolean = true
) {
    // Subtle CRT scanline animation and terminal screen curvature simulation
    val infiniteTransition = rememberInfiniteTransition(label = "crt")
    
    val lineOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 40f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "lines"
    )

    val flickerOpacity by if (flickerEnabled) {
        infiniteTransition.animateFloat(
            initialValue = 0.98f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(80, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "flicker"
        )
    } else {
        remember { mutableStateOf(1.0f) }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height

        // Draw horizontal raster scanlines using a high-performance GPU-accelerated repeating gradient
        val scanlineColor = Color(0xFF00FFCC).copy(alpha = scanlineOpacity * flickerOpacity)
        val scanlineBrush = Brush.linearGradient(
            0.0f to scanlineColor,
            0.15f to Color.Transparent,
            0.85f to Color.Transparent,
            1.0f to scanlineColor,
            start = Offset(0f, lineOffset),
            end = Offset(0f, lineOffset + 12f),
            tileMode = TileMode.Repeated
        )
        drawRect(brush = scanlineBrush)

        // Draw vignette overlay representing curved retro glass bezel shadows
        val strokeWidth = 32f
        drawRect(
            color = Color(0x3B000000),
            style = Stroke(width = strokeWidth)
        )
    }
}
