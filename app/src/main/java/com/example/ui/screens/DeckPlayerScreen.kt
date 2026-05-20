package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.TrackEntity
import com.example.ui.components.CassetteTapeCanvas
import com.example.ui.components.VinylRecordCanvas
import com.example.ui.components.VuMeterCanvas
import com.example.ui.theme.*
import com.example.ui.viewmodel.RetroViperViewModel
import kotlin.math.roundToInt

@Composable
fun DeckPlayerScreen(
    viewModel: RetroViperViewModel,
    modifier: Modifier = Modifier
) {
    val isPlaying by viewModel.isPlaying.collectAsState()
    val currentTrack by viewModel.currentTrack.collectAsState()
    val currentPosL by viewModel.currentPosition.collectAsState()
    val durationL by viewModel.duration.collectAsState()
    val tapeSpeed by viewModel.tapeSpeed.collectAsState()
    val vuLevels by viewModel.vuLevels.collectAsState()
    val visMode by viewModel.visualizationMode.collectAsState()
    val sleepTimer by viewModel.sleepMinutesLeft.collectAsState()

    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .verticalScroll(scrollState),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        // Screen Top LED display
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, RetroPrimary.copy(alpha = 0.5f), RoundedCornerShape(8.dp)),
            colors = CardDefaults.cardColors(containerColor = RetroBackground.copy(alpha = 0.8f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "DECK: ONLINE",
                    color = RetroPrimary,
                    fontSize = 11.sp,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
                if (sleepTimer > 0) {
                    Text(
                        text = "💤 SLEEP: ${sleepTimer}M",
                        color = RetroSecondary,
                        fontSize = 11.sp,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "PITCH: ${(tapeSpeed * 100).roundToInt()}%",
                    color = RetroYellow,
                    fontSize = 11.sp,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Visual mode selector (Cassette tape 📼 vs Vinyl 33rpm 💿)
        Row(
            modifier = Modifier
                .wrapContentWidth()
                .border(2.dp, RetroMutedPurple, RoundedCornerShape(12.dp))
                .background(RetroBackground, RoundedCornerShape(12.dp)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val tapeSelected = visMode == "CASSETTE"
            
            // Cassette Button
            Box(
                modifier = Modifier
                    .testTag("vis_mode_cassette")
                    .clip(RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp))
                    .background(if (tapeSelected) RetroPrimary else Color.Transparent)
                    .clickable { viewModel.setVisualizationMode("CASSETTE") }
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "📼 CASSETTE",
                    color = if (tapeSelected) RetroBackground else RetroTextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                )
            }

            // Vinyl Button
            Box(
                modifier = Modifier
                    .testTag("vis_mode_vinyl")
                    .clip(RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp))
                    .background(if (!tapeSelected) RetroSecondary else Color.Transparent)
                    .clickable { viewModel.setVisualizationMode("VINYL") }
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "💿 VINYL 33",
                    color = if (!tapeSelected) RetroBackground else RetroTextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Active visual display block (Animated Canvas)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(2.dp, RetroPrimary.copy(alpha = 0.3f), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            val progressFactor = if (durationL > 0) currentPosL.toFloat() / durationL else 0.5f

            if (visMode == "CASSETTE") {
                CassetteTapeCanvas(
                    isPlaying = isPlaying,
                    title = currentTrack?.title ?: "OFF SYSTEM",
                    artist = currentTrack?.artist ?: "GRID DECK",
                    tapeSpeed = tapeSpeed,
                    tapeColor = if (currentTrack?.isFavorite == true) RetroSecondary else RetroPrimary,
                    progress = progressFactor,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                VinylRecordCanvas(
                    isPlaying = isPlaying,
                    tapeSpeed = tapeSpeed,
                    labelColor = if (currentTrack?.isFavorite == true) RetroSecondary else RetroPrimary,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Responsive metadata text card (Grid Console style)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(2.dp, RetroMutedPurple, RoundedCornerShape(12.dp)),
            colors = CardDefaults.cardColors(containerColor = RetroSurface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
            ) {
                Text(
                    text = currentTrack?.title ?: "No Ribbon Spool Active",
                    color = RetroTextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "BY: ${currentTrack?.artist ?: "Terminal Console"}",
                        color = RetroPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                    )
                    Text(
                        text = currentTrack?.genre ?: "Synthwave",
                        color = RetroYellow,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Equalizer VU Meter LED bar displaying jumping channels
        VuMeterCanvas(
            levels = vuLevels,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .border(1.5.dp, RetroPrimary.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Time sliders & playback controls
        val positionF = currentPosL.toFloat()
        val durationF = durationL.toFloat().coerceAtLeast(1f)
        var sliderState by remember(currentPosL) { mutableStateOf(positionF) }

        Slider(
            value = sliderState,
            onValueChange = { sliderState = it },
            onValueChangeFinished = { viewModel.seekTo(sliderState.toLong()) },
            valueRange = 0f..durationF,
            colors = SliderDefaults.colors(
                thumbColor = RetroPrimary,
                activeTrackColor = RetroPrimary,
                inactiveTrackColor = RetroMutedPurple
            ),
            modifier = Modifier.fillMaxWidth().testTag("deck_progress_slider")
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = formatDuration(currentPosL),
                color = RetroTextSecondary,
                fontSize = 12.sp,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
            )
            Text(
                text = formatDuration(durationL),
                color = RetroTextSecondary,
                fontSize = 12.sp,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Action controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Favorite Button
            IconButton(
                onClick = {
                    currentTrack?.let {
                        viewModel.toggleFavorite(it.id, !it.isFavorite)
                    }
                },
                modifier = Modifier.testTag("deck_fav_button")
            ) {
                Icon(
                    imageVector = if (currentTrack?.isFavorite == true) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = "Favorite Toggle",
                    tint = if (currentTrack?.isFavorite == true) RetroSecondary else RetroTextSecondary,
                    modifier = Modifier.size(24.dp)
                )
            }

            // Previous Button (Styled as retro mechanical walkman key!)
            IconButton(
                onClick = { viewModel.playPrevious() },
                modifier = Modifier
                    .size(48.dp)
                    .background(RetroSurface, RoundedCornerShape(50))
                    .border(1.dp, RetroPrimary.copy(alpha = 0.5f), RoundedCornerShape(50))
                    .testTag("deck_prev_button")
            ) {
                Text(
                    text = "◀◀",
                    color = RetroTextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                )
            }

            // Play/Pause circular mechanical button
            IconButton(
                onClick = { viewModel.togglePlayPause() },
                modifier = Modifier
                    .size(64.dp)
                    .background(RetroTertiary, RoundedCornerShape(50))
                    .border(2.dp, RetroTextPrimary, RoundedCornerShape(50))
                    .testTag("deck_play_pause_button")
            ) {
                Text(
                    text = if (isPlaying) "❚❚" else "▶",
                    color = RetroTextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                )
            }

            // Next Button
            IconButton(
                onClick = { viewModel.playNext() },
                modifier = Modifier
                    .size(48.dp)
                    .background(RetroSurface, RoundedCornerShape(50))
                    .border(1.dp, RetroPrimary.copy(alpha = 0.5f), RoundedCornerShape(50))
                    .testTag("deck_next_button")
            ) {
                Text(
                    text = "▶▶",
                    color = RetroTextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                )
            }

            // EQ Dial panel helper redirect
            IconButton(
                onClick = { viewModel.selectTab(3) },
                modifier = Modifier.testTag("deck_gear_redirect")
            ) {
                Text(
                    text = "🎛️",
                    color = RetroPrimary,
                    fontSize = 18.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Tape Speed Pitch Controller
        Text(
            text = "CASSETTE TAPE SPINDLE PITCH",
            color = RetroPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "0.5x",
                color = RetroTextSecondary,
                fontSize = 11.sp,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                modifier = Modifier.width(36.dp)
            )
            Slider(
                value = tapeSpeed,
                onValueChange = { viewModel.setTapePitch(it) },
                valueRange = 0.5f..2.0f,
                colors = SliderDefaults.colors(
                    thumbColor = RetroYellow,
                    activeTrackColor = RetroYellow,
                    inactiveTrackColor = RetroMutedPurple
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("deck_pitch_slider")
            )
            Text(
                text = "2.0x",
                color = RetroTextSecondary,
                fontSize = 11.sp,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                modifier = Modifier.width(36.dp),
                textAlign = TextAlign.End
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

// Helper to format track times
fun formatDuration(ms: Long): String {
    val totalSec = ms / 1000
    val min = totalSec / 60
    val sec = totalSec % 60
    return String.format("%02d:%02d", min, sec)
}
