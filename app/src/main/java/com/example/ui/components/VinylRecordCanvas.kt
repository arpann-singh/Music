package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import com.example.ui.theme.*

@Composable
fun VinylRecordCanvas(
    isPlaying: Boolean,
    tapeSpeed: Float,
    labelColor: Color = RetroSecondary,
    modifier: Modifier = Modifier
) {
    // Elegant rotation rate model simulating standard 33 RPM scaled by pitch
    val infiniteTransition = rememberInfiniteTransition(label = "vinylRecord")
    val rotationAngle by if (isPlaying) {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = (1800 / tapeSpeed).coerceIn(300f, 5000f).toInt(),
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "spin"
        )
    } else {
        remember { mutableStateOf(0f) }
    }

    Box(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
        ) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            
            val outerRadius = h * 0.48f

            // Shadow under record
            drawCircle(
                color = Color.Black.copy(alpha = 0.5f),
                radius = outerRadius + 2f,
                center = Offset(cx + 4f, cy + 4f)
            )

            // 1. Draw Main Vinyl Wax body (Deep Matte Jet-black)
            drawCircle(
                color = Color(0xFF121212),
                radius = outerRadius,
                center = Offset(cx, cy)
            )

            // 2. Draw Vinyl Sound-Grooves (Concentric delicate lines)
            val grooveCount = 8
            for (i in 0 until grooveCount) {
                val grRadius = outerRadius * (0.45f + (i * 0.06f))
                drawCircle(
                    color = Color.White.copy(alpha = 0.04f + (i % 2) * 0.02f),
                    radius = grRadius,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.0f)
                )
            }

            // 3. Draw Rotating Central Label & Peg hole
            withTransform({
                rotate(rotationAngle, Offset(cx, cy))
            }) {
                val labelRadius = outerRadius * 0.38f
                
                // Neon Color core label disk background
                drawCircle(
                    color = labelColor,
                    radius = labelRadius,
                    center = Offset(cx, cy)
                )

                // Sub-ring detailing
                drawCircle(
                    color = RetroBackground,
                    radius = labelRadius * 0.85f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.0f)
                )

                // High-fidelity central ring design (decorations)
                drawCircle(
                    color = RetroBackground,
                    radius = labelRadius * 0.4f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.5f)
                )

                // Decorative strobe-lines in Neon Teal
                val lines = 8
                for (li in 0 until lines) {
                    val angleRad = Math.toRadians((li * (360.0 / lines)))
                    val lenStart = labelRadius * 0.5f
                    val lenEnd = labelRadius * 0.8f
                    val lxS = cx + (lenStart * Math.cos(angleRad)).toFloat()
                    val lyS = cy + (lenStart * Math.sin(angleRad)).toFloat()
                    val lxE = cx + (lenEnd * Math.cos(angleRad)).toFloat()
                    val lyE = cy + (lenEnd * Math.sin(angleRad)).toFloat()
                    
                    drawLine(
                        color = RetroPrimary.copy(alpha = 0.5f),
                        start = Offset(lxS, lyS),
                        end = Offset(lxE, lyE),
                        strokeWidth = 2f
                    )
                }
            }

            // 4. Central peg spindle hole cutout (stationary)
            drawCircle(
                color = RetroBackground,
                radius = outerRadius * 0.08f,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = RetroTextPrimary,
                radius = outerRadius * 0.04f,
                center = Offset(cx, cy)
            )

            // 5. Stylus Tonearm Needle representation!
            // We draw a gorgeous silver vintage needle crossing from top right into the wax
            val armStartX = cx + outerRadius * 0.7f
            val armStartY = cy - outerRadius * 0.9f
            val armMidX = cx + outerRadius * 0.45f
            val armMidY = cy - outerRadius * 0.4f
            val armEndX = cx + outerRadius * 0.3f
            val armEndY = cy + outerRadius * 0.1f // sitting on groove!

            // Needle shadow
            drawLine(
                color = Color.Black.copy(alpha = 0.4f),
                start = Offset(armStartX + 5f, armStartY + 5f),
                end = Offset(armMidX + 5f, armMidY + 5f),
                strokeWidth = 6f
            )
            drawLine(
                color = Color.Black.copy(alpha = 0.4f),
                start = Offset(armMidX + 5f, armMidY + 5f),
                end = Offset(armEndX + 5f, armEndY + 5f),
                strokeWidth = 3f
            )

            // Metallic arm tube
            drawLine(
                color = Color(0xFFDCDCDC), // vintage silver
                start = Offset(armStartX, armStartY),
                end = Offset(armMidX, armMidY),
                strokeWidth = 5.5f
            )
            drawLine(
                color = Color(0xFFB5B5B5),
                start = Offset(armMidX, armMidY),
                end = Offset(armEndX, armEndY),
                strokeWidth = 2.5f
            )

            // Headshell cartridge sitting at the groove point
            drawRoundRect(
                color = RetroTertiary,
                topLeft = Offset(armEndX - 10f, armEndY - 6f),
                size = Size(20f, 12f),
                cornerRadius = CornerRadius(2f, 2f)
            )
        }
    }
}
