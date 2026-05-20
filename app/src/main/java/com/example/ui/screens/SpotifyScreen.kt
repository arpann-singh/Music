package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.theme.*
import com.example.ui.viewmodel.RetroViperViewModel
import com.example.data.repository.SpotifyPlaylist
import com.example.data.repository.SpotifyTrack

@Composable
fun SpotifyScreen(
    viewModel: RetroViperViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    
    val isConnected by viewModel.isSpotifyConnected.collectAsState()
    val isSandbox by viewModel.isSpotifySandbox.collectAsState()
    val displayName by viewModel.spotifyUserDisplayName.collectAsState()
    val picUrl by viewModel.spotifyUserPicUrl.collectAsState()
    val playlists by viewModel.spotifyPlaylists.collectAsState()
    val selectedTracks by viewModel.spotifySelectedTracks.collectAsState()
    val isLoading by viewModel.isSpotifyLoading.collectAsState()
    val isLiveSync by viewModel.isSpotifyLiveSync.collectAsState()
    
    // Track Sync Metadata
    val liveTrack by viewModel.currentTrack.collectAsState()
    val liveIsPlaying by viewModel.isPlaying.collectAsState()
    val livePosition by viewModel.currentPosition.collectAsState()
    val liveDuration by viewModel.duration.collectAsState()

    var activePlaylistId by remember { mutableStateOf<String?>(null) }
    var activePlaylistName by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(14.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Module title block with custom terminal overlay
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.5.dp, Color(0xFF1DB954), RoundedCornerShape(10.dp))
                .background(RetroSurface)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "🎵",
                fontSize = 24.sp,
                modifier = Modifier.padding(end = 10.dp)
            )
            Column {
                Text(
                    text = "SPOTIFY TRANSCEIVER LINK",
                    color = Color(0xFF1DB954),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                )
                Text(
                    text = "Sync analog spools live with your Spotify account grid",
                    color = RetroTextSecondary,
                    fontSize = 9.sp,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                )
            }
        }

        if (!isConnected) {
            // UNCONNECTED STATE: Show setup instructions, API key check, sandbox option
            val isKeysOk = viewModel.isSpotifyKeysConfigured()

            Card(
                colors = CardDefaults.cardColors(containerColor = RetroSurface),
                border = BorderStroke(1.dp, RetroMutedPurple),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "📡 TELEMETRY HANDSHAKE PROTOCOL",
                        color = RetroYellow,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                    )
                    
                    Text(
                        text = "To establish a real-time diagnostic handshake with your Spotify player, you can register a developer client inside the Spotify portal:",
                        color = RetroTextPrimary,
                        fontSize = 11.sp,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                    )

                    Column(
                        modifier = Modifier
                            .background(Color.Black.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "1. Navigate to developer.spotify.com",
                            color = RetroTextSecondary,
                            fontSize = 10.sp,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                        )
                        Text(
                            text = "2. Create a new App on the controller dashboard",
                            color = RetroTextSecondary,
                            fontSize = 10.sp,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                        )
                        Text(
                            text = "3. Add Redirect URI: retrogroove://spotify-callback",
                            color = RetroTextSecondary,
                            fontSize = 10.sp,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                        )
                        Text(
                            text = "4. Attach Client ID & Secret to your Google AI Studio Secrets Panel as SPOTIFY_CLIENT_ID and SPOTIFY_CLIENT_SECRET",
                            color = RetroTextSecondary,
                            fontSize = 10.sp,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                        )
                    }

                    HorizontalDivider(color = RetroMutedPurple, thickness = 1.dp)

                    // Display configuration status
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "CONFIGURED STATUS",
                            color = RetroTextSecondary,
                            fontSize = 10.sp,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(if (isKeysOk) RetroGreen else RetroSecondary)
                            )
                            Text(
                                text = if (isKeysOk) " READY" else " MISSING BUILD KEYS",
                                color = if (isKeysOk) RetroGreen else RetroSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                            )
                        }
                    }

                    // Action controls: Real login or Sandbox connect!
                    if (isKeysOk) {
                        Button(
                            onClick = { viewModel.startSpotifyConnectFlow(context) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1DB954)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("connect_spotify_btn")
                        ) {
                            Icon(Icons.Filled.AccountBox, contentDescription = "Connect", tint = Color.Black)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "CONNECT REAL SPOTIFY TAPE",
                                color = Color.Black,
                                fontWeight = FontWeight.Bold,
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                fontSize = 11.sp
                            )
                        }
                    } else {
                        // Warn they are missing keys but helpfully let them trigger sandbox instantly
                        Text(
                            text = "⚠️ Build variables are unset. Configure AI Studio Secrets panel, or bypass with our Demo Sandbox module below to check out the visuals instantly!",
                            color = RetroSecondary,
                            fontSize = 10.sp,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }

                    Button(
                        onClick = { viewModel.activateSpotifySandbox() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                        border = BorderStroke(1.dp, RetroPrimary),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("connect_sandbox_btn")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = "Sandbox", tint = RetroPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "ACTIVATE DEMO SANDBOX MODE",
                            color = RetroPrimary,
                            fontWeight = FontWeight.Bold,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        } else {
            // CONNECTED STATE: Show user, sync trigger, playlists & loaded tracks
            Card(
                colors = CardDefaults.cardColors(containerColor = RetroSurface),
                border = BorderStroke(1.2.dp, Color(0xFF1DB954)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Profile info
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (picUrl.isNotEmpty()) {
                                AsyncImage(
                                    model = picUrl,
                                    contentDescription = "User Avatar",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(50))
                                        .border(1.dp, Color(0xFF1DB954), RoundedCornerShape(50))
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(Color.Black)
                                        .border(1.dp, Color(0xFF1DB954), RoundedCornerShape(50)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("🎧", fontSize = 18.sp)
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = displayName.uppercase(),
                                    color = RetroTextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                                )
                                Text(
                                    text = if (isSandbox) "DEMO EMULATED CHANNEL" else "REAL SPOTIFY LINKED",
                                    color = if (isSandbox) RetroPrimary else RetroGreen,
                                    fontSize = 8.sp,
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                                )
                            }
                        }

                        Button(
                            onClick = { viewModel.disconnectSpotify() },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                            border = BorderStroke(1.dp, RetroSecondary.copy(alpha = 0.8f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Text(
                                text = "DECOUPLE",
                                color = RetroSecondary,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                            )
                        }
                    }

                    HorizontalDivider(color = RetroMutedPurple, thickness = 1.dp)

                    // LIVE SYNC CONTROLLER CARD: This is where we bridge Spotify play state to local Cassette visualizer
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.Black, RoundedCornerShape(10.dp))
                            .border(1.dp, if (isLiveSync) RetroPrimary else RetroMutedPurple, RoundedCornerShape(10.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "📟 LIVE DECK SYNC TELEMETRY",
                                    color = if (isLiveSync) RetroPrimary else RetroTextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                                )
                                Text(
                                    text = "Bridge active plays directly, spinning retro reels in sync",
                                    color = RetroTextSecondary,
                                    fontSize = 8.sp,
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                                )
                            }
                            Switch(
                                checked = isLiveSync,
                                onCheckedChange = { viewModel.toggleSpotifyLiveSync() },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = RetroPrimary,
                                    checkedTrackColor = RetroPrimary.copy(alpha = 0.3f),
                                    uncheckedThumbColor = RetroTextSecondary,
                                    uncheckedTrackColor = RetroSurface
                                ),
                                modifier = Modifier.testTag("spotify_sync_switch")
                            )
                        }

                        AnimatedVisibility(
                            visible = isLiveSync,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, RetroPrimary.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
                                        .background(RetroSurface.copy(alpha = 0.5f))
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (liveIsPlaying) Icons.Filled.Refresh else Icons.Filled.PlayArrow,
                                        contentDescription = "Playing Indicator",
                                        tint = RetroPrimary,
                                        modifier = Modifier
                                            .size(24.dp)
                                            .padding(end = 4.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = liveTrack?.title?.uppercase() ?: "NO TRACK DETECTED",
                                            color = RetroPrimary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                                        )
                                        Text(
                                            text = "ARTIST: ${liveTrack?.artist?.uppercase() ?: "UNKNOWN SOURCE"}",
                                            color = RetroTextPrimary,
                                            fontSize = 9.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                                        )
                                    }
                                    
                                    Box(
                                        modifier = Modifier
                                            .background(Color.Black, RoundedCornerShape(4.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = if (liveIsPlaying) "SPOOLING" else "PAUSED",
                                            color = if (liveIsPlaying) RetroGreen else RetroSecondary,
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                                        )
                                    }
                                }

                                if (liveDuration > 0) {
                                    val progressPct = livePosition.toFloat() / liveDuration.toFloat()
                                    Column {
                                        LinearProgressIndicator(
                                            progress = { progressPct.coerceIn(0f, 1f) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(4.dp)
                                                .clip(RoundedCornerShape(2.dp)),
                                            color = RetroPrimary,
                                            trackColor = RetroMutedPurple
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = formatSpotifyDuration(livePosition),
                                                color = RetroTextSecondary,
                                                fontSize = 8.sp,
                                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                                            )
                                            Text(
                                                text = formatSpotifyDuration(liveDuration),
                                                color = RetroTextSecondary,
                                                fontSize = 8.sp,
                                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Playlists grid/list
            Text(
                text = "📁 SELECT RETRO PLAYLIST FOR SPOOL IMPORT",
                color = RetroSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                modifier = Modifier.padding(top = 4.dp)
            )

            if (isLoading && activePlaylistId == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = RetroPrimary)
                }
            } else {
                playlists.forEach { pl ->
                    val isSelected = activePlaylistId == pl.id
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                if (isSelected) RetroYellow else RetroMutedPurple,
                                RoundedCornerShape(8.dp)
                            )
                            .background(RetroSurface)
                            .clickable {
                                if (isSelected) {
                                    activePlaylistId = null
                                } else {
                                    activePlaylistId = pl.id
                                    activePlaylistName = pl.name
                                    viewModel.selectSpotifyPlaylist(pl.id)
                                }
                            }
                            .padding(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                if (pl.imageUrl.isNotEmpty()) {
                                    AsyncImage(
                                        model = pl.imageUrl,
                                        contentDescription = "Playlist Art",
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Color.Black),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("💾", fontSize = 16.sp)
                                    }
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = pl.name.uppercase(),
                                        color = if (isSelected) RetroYellow else RetroTextPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                                    )
                                    Text(
                                        text = "${pl.trackCount} TUNES // ${pl.description}",
                                        color = RetroTextSecondary,
                                        fontSize = 8.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                                    )
                                }
                            }
                            Icon(
                                imageVector = if (isSelected) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                                contentDescription = "Expand Status",
                                tint = if (isSelected) RetroYellow else RetroTextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        AnimatedVisibility(
                            visible = isSelected,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 10.dp)
                                    .border(1.dp, RetroMutedPurple, RoundedCornerShape(6.dp))
                                    .background(Color.Black.copy(alpha = 0.3f))
                                    .padding(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "TRACKS IN ${activePlaylistName.uppercase()}:",
                                    color = RetroTextSecondary,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                    modifier = Modifier.padding(bottom = 2.dp)
                                )

                                if (isLoading) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(color = RetroYellow, modifier = Modifier.size(24.dp))
                                    }
                                } else if (selectedTracks.isEmpty()) {
                                    Text(
                                        text = "No tracks found in playlist mainframe.",
                                        color = RetroTextSecondary,
                                        fontSize = 10.sp,
                                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                        modifier = Modifier.padding(8.dp)
                                    )
                                } else {
                                    selectedTracks.forEach { track ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(RetroSurface.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
                                                .border(0.5.dp, RetroMutedPurple.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                                                .clickable {
                                                    viewModel.loadSpotifyTrackIntoTape(track)
                                                }
                                                .padding(8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = track.name,
                                                    color = RetroTextPrimary,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                                                )
                                                Text(
                                                    text = track.artist,
                                                    color = RetroTextSecondary,
                                                    fontSize = 9.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                                                )
                                            }

                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = "LOAD TAPE ",
                                                    color = RetroPrimary,
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                                                )
                                                Icon(
                                                    imageVector = Icons.Filled.AddCircle,
                                                    contentDescription = "Load track on Cassette",
                                                    tint = RetroPrimary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatSpotifyDuration(ms: Long): String {
    val secTotal = ms / 1000
    val min = secTotal / 60
    val sec = secTotal % 60
    return String.format("%02d:%02d", min, sec)
}
