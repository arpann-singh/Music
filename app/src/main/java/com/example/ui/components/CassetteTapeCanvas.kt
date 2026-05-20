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
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.example.ui.theme.*
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CassetteTapeCanvas(
    isPlaying: Boolean,
    title: String,
    artist: String,
    tapeSpeed: Float,
    tapeColor: Color = RetroSecondary,
    progress: Float = 0.5f, // 0.0 to 1.0
    modifier: Modifier = Modifier
) {
    // Rotation angle animator linked to playing status and adjusted by tempo speed
    val infiniteTransition = rememberInfiniteTransition(label = "tapeReels")
    val rotationAngle by if (isPlaying) {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = (2400 / tapeSpeed).coerceIn(400f, 6000f).toInt(),
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "spin"
        )
    } else {
        remember { mutableStateOf(0f) }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(210.dp),
        contentAlignment = androidx.compose.ui.Alignment.Center
    ) {
        Canvas(
            modifier = Modifier.fillMaxSize()
        ) {
            val w = size.width
            val h = size.height

            // 1. Draw outer plastic casing (bevel shadow and body)
            val outerCorner = CornerRadius(20f, 20f)
            
            // Bevel bottom shadow in solid black
            drawRoundRect(
                color = Color.Black,
                topLeft = Offset(4f, 8f),
                size = Size(w - 8f, h - 12f),
                cornerRadius = outerCorner
            )

            // Main dark navy slate shell
            drawRoundRect(
                color = RetroSurface,
                topLeft = Offset(0f, 0f),
                size = Size(w, h - 8f),
                cornerRadius = outerCorner
            )

            // Outer golden-teal bezel line
            drawRoundRect(
                color = RetroPrimary.copy(alpha = 0.6f),
                topLeft = Offset(2f, 2f),
                size = Size(w - 4f, h - 12f),
                cornerRadius = outerCorner,
                style = Stroke(width = 3.5f)
            )

            // 2. Draw Screws at four corners
            val screwRadius = 6f
            val sDist = 18f
            val screwColor = RetroTextPrimary.copy(alpha = 0.4f)
            
            // Top Left, Top Right, Bottom Left, Bottom Right Screws
            drawCircle(screwColor, screwRadius, Offset(sDist, sDist))
            drawCircle(screwColor, screwRadius, Offset(w - sDist, sDist))
            drawCircle(screwColor, screwRadius, Offset(sDist, h - sDist - 8f))
            drawCircle(screwColor, screwRadius, Offset(w - sDist, h - sDist - 8f))

            // 3. Draw Tape Label Sheet (Sticker Label inside)
            val labelMarginH = w * 0.08f
            val labelMarginV = h * 0.12f
            val labelWidth = w - (labelMarginH * 2.0f)
            val labelHeight = h * 0.62f
            val labelCorner = CornerRadius(10f, 10f)

            // Warm Cream Label background
            drawRoundRect(
                color = RetroTextPrimary,
                topLeft = Offset(labelMarginH, labelMarginV),
                size = Size(labelWidth, labelHeight),
                cornerRadius = labelCorner
            )

            // Custom colored graphic stripes along the label sticker (Mixtape themed stripes!)
            drawRect(
                color = tapeColor.copy(alpha = 0.85f),
                topLeft = Offset(labelMarginH, labelMarginV + labelHeight * 0.08f),
                size = Size(labelWidth, labelHeight * 0.15f)
            )
            drawRect(
                color = RetroYellow.copy(alpha = 0.85f),
                topLeft = Offset(labelMarginH, labelMarginV + labelHeight * 0.23f),
                size = Size(labelWidth, labelHeight * 0.06f)
            )

            // Label text placeholders
            // Draw a subtle pen-scribbled style line for Name & Artist labels
            val lineY1 = labelMarginV + labelHeight * 0.38f
            drawLine(
                color = RetroBackground.copy(alpha = 0.35f),
                start = Offset(labelMarginH + 16f, lineY1),
                end = Offset(labelMarginH + labelWidth - 16f, lineY1),
                strokeWidth = 2f
            )

            // 4. Central Window opening displaying spooled tape ribbons
            val winW = labelWidth * 0.44f
            val winH = labelHeight * 0.44f
            val winX = labelMarginH + (labelWidth - winW) / 2f
            val winY = labelMarginV + (labelHeight - winH) / 1.15f
            val winCorner = CornerRadius(6f, 6f)

            // Black inner window pocket
            drawRoundRect(
                color = RetroBackground,
                topLeft = Offset(winX, winY),
                size = Size(winW, winH),
                cornerRadius = winCorner
            )

            // Expose background plastic/screws
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.8f),
                topLeft = Offset(winX + 2f, winY + 2f),
                size = Size(winW - 4f, winH - 4f),
                cornerRadius = winCorner
            )

            // Draw Reel Spindles
            val leftReelX = winX + winW * 0.24f
            val rightReelX = winX + winW * 0.76f
            val reelY = winY + winH * 0.5f

            // 5. Draw spool wound tape ribbon shadows
            // Tape ribbon sizes grow and shrink on left or right spools depending on progress!
            // Left tape size is inversely proportional to progress. Right tape size is proportional.
            val maxTapeRadius = winH * 0.82f
            val minTapeRadius = winH * 0.33f
            
            val leftTapeRadius = minTapeRadius + (maxTapeRadius - minTapeRadius) * (1.0f - progress)
            val rightTapeRadius = minTapeRadius + (maxTapeRadius - minTapeRadius) * progress

            // Metallic dark brown tape color (#3E2A1E)
            val tapeRibbonColor = Color(0xFF3B2A1F)
            drawCircle(tapeRibbonColor, leftTapeRadius, Offset(leftReelX, reelY))
            drawCircle(tapeRibbonColor, rightTapeRadius, Offset(rightReelX, reelY))

            // 6. DRAW SPINNING DECK HUB SPINDLES (Gears)
            drawReelHub(leftReelX, reelY, rotationAngle, winH)
            drawReelHub(rightReelX, reelY, rotationAngle, winH)

            // Transparent glass overlay on the tape window
            drawRoundRect(
                color = Color.White.copy(alpha = 0.08f),
                topLeft = Offset(winX, winY),
                size = Size(winW, winH),
                cornerRadius = winCorner
            )
            // Reflection glare diagonal line
            drawLine(
                color = Color.White.copy(alpha = 0.12f),
                start = Offset(winX, winY + winH * 0.8f),
                end = Offset(winX + winW * 0.7f, winY),
                strokeWidth = 3f
            )
        }

        // Tactile handwritten label text overlay
        Column(
            modifier = Modifier
                .fillMaxWidth(0.74f)
                .align(androidx.compose.ui.Alignment.TopCenter)
                .padding(top = 74.dp),
            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
        ) {
            androidx.compose.material3.Text(
                text = "SIDE A — ${title.uppercase()}",
                color = RetroBackground,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            androidx.compose.material3.Text(
                text = "BY: ${artist.uppercase()}",
                color = RetroBackground.copy(alpha = 0.7f),
                fontSize = 9.sp,
                fontWeight = FontWeight.Normal,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawReelHub(
    cx: Float,
    cy: Float,
    rotation: Float,
    winHeight: Float
) {
    val outerHubRadius = winHeight * 0.25f
    val innerHubRadius = winHeight * 0.14f

    // 1. Outer gear ring circle
    drawCircle(
        color = RetroTextPrimary,
        radius = outerHubRadius,
        center = Offset(cx, cy)
    )

    // 2. Rotate and draw the gear spoke teeth!
    withTransform({
        rotate(rotation, Offset(cx, cy))
    }) {
        val teethCount = 6
        val toothRadius = outerHubRadius * 0.75f
        
        for (i in 0 until teethCount) {
            val angleRad = Math.toRadians((i * (360.0 / teethCount)).toDouble())
            val tx = cx + (toothRadius * cos(angleRad)).toFloat()
            val ty = cy + (toothRadius * sin(angleRad)).toFloat()
            
            // Draw gear spoke block lines
            drawLine(
                color = RetroBackground,
                start = Offset(cx, cy),
                end = Offset(tx, ty),
                strokeWidth = outerHubRadius * 0.22f
            )
        }

        // Inner center gear hollow cutout
        drawCircle(
            color = RetroBackground,
            radius = innerHubRadius,
            center = Offset(cx, cy)
        )

        // Draw center golden metal ring
        drawCircle(
            color = RetroPrimary,
            radius = innerHubRadius * 0.5f,
            center = Offset(cx, cy),
            style = Stroke(width = 2.5f)
        )
    }
}
