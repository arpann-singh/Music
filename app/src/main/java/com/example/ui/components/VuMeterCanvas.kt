package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.ui.theme.RetroBackground
import com.example.ui.theme.RetroMutedPurple

@Composable
fun VuMeterCanvas(
    levels: FloatArray,
    modifier: Modifier = Modifier
) {
    // Elegant canvas reflecting 16 glowing channels with segmented physical-looking bands
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(72.dp)
            .background(RetroBackground.copy(alpha = 0.6f))
    ) {
        val width = size.width
        val height = size.height

        val channelCount = 16
        val paddingBetweenChannels = 6f
        val channelWidth = (width - (paddingBetweenChannels * (channelCount - 1))) / channelCount
        
        val maxSegments = 10
        val segmentPadding = 3f
        val segmentHeight = (height - (segmentPadding * (maxSegments - 1))) / maxSegments

        for (ch in 0 until channelCount) {
            val levelValue = if (ch < levels.size) levels[ch] else 0.0f
            // active segment count is level scaled by maximum segments
            val activeSegmentCount = (levelValue * maxSegments).toInt().coerceIn(0, maxSegments)

            val xPos = ch * (channelWidth + paddingBetweenChannels)

            for (seg in 0 until maxSegments) {
                // drawing bottom-up: segment indices rise upwards
                val isActive = seg < activeSegmentCount
                val yPos = height - ((seg + 1) * (segmentHeight + segmentPadding))

                // determine neon retro color band
                val segmentColor = when {
                    !isActive -> RetroMutedPurple.copy(alpha = 0.15f)
                    seg >= 8 -> Color(0xFFFF2D78) // Hot Pink (Redline Peak Zone)
                    seg >= 5 -> Color(0xFFFFD700) // Golden Yellow (Warning Headroom Zone)
                    else -> Color(0xFF00FFCC)     // Neon Teal (Optimal Level Zone)
                }

                drawRoundRect(
                    color = segmentColor,
                    topLeft = Offset(xPos, yPos),
                    size = Size(channelWidth, segmentHeight),
                    cornerRadius = CornerRadius(2f, 2f)
                )
            }
        }
    }
}
