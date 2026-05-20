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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.MixtapeEntity
import com.example.data.db.TrackEntity
import com.example.ui.theme.*
import com.example.ui.viewmodel.RetroViperViewModel

// Safely parses hex and prevents startup or dynamic coloring crashes
private fun safeParseColor(colorHex: String?, defaultColor: Color = RetroSecondary): Color {
    if (colorHex == null || colorHex.isBlank()) return defaultColor
    return try {
        Color(android.graphics.Color.parseColor(colorHex))
    } catch (e: Exception) {
        try {
            Color(android.graphics.Color.parseColor(colorHex.trim()))
        } catch (e2: Exception) {
            defaultColor
        }
    }
}

@Composable
fun TapeLibraryScreen(
    viewModel: RetroViperViewModel,
    modifier: Modifier = Modifier
) {
    val allTracks by viewModel.allTracks.collectAsState()
    val favorites by viewModel.favoriteTracks.collectAsState()
    val mixtapes by viewModel.mixtapes.collectAsState()
    val activeTrack by viewModel.currentTrack.collectAsState()

    var showAddTrackForm by remember { mutableStateOf(false) }
    var showAddMixtapeForm by remember { mutableStateOf(false) }

    // Toggle sub-tabs inside Library: 0=Songs, 1=Mixtapes, 2=Favorites
    var subTabSelection by remember { mutableStateOf(0) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(14.dp)
    ) {
        // Library sub-navigation tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, RetroMutedPurple, RoundedCornerShape(10.dp))
                .background(Color.Black.copy(alpha = 0.3f), RoundedCornerShape(10.dp)),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            val tabs = listOf("🎶 SONGS", "📼 MIXTAPES", "💖 FAVS")
            tabs.forEachIndexed { index, title ->
                val isSel = subTabSelection == index
                Box(
                    modifier = Modifier
                        .testTag("lib_sub_tab_$index")
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSel) RetroPrimary.copy(alpha = 0.2f) else Color.Transparent)
                        .clickable { subTabSelection = index }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        color = if (isSel) RetroPrimary else RetroTextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Create buttons bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    showAddTrackForm = !showAddTrackForm
                    if (showAddTrackForm) showAddMixtapeForm = false
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("btn_show_add_track"),
                colors = ButtonDefaults.buttonColors(containerColor = RetroSurface),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, RetroPrimary.copy(alpha = 0.5f))
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (showAddTrackForm) Icons.Filled.Close else Icons.Filled.Add,
                        contentDescription = "Toggle Track Add",
                        tint = RetroPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (showAddTrackForm) "CLOSE" else "NEW TRACK",
                        color = RetroTextPrimary,
                        fontSize = 11.sp,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Button(
                onClick = {
                    showAddMixtapeForm = !showAddMixtapeForm
                    if (showAddMixtapeForm) showAddTrackForm = false
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("btn_show_add_mixtape"),
                colors = ButtonDefaults.buttonColors(containerColor = RetroSurface),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, RetroSecondary.copy(alpha = 0.5f))
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (showAddMixtapeForm) Icons.Filled.Close else Icons.Filled.Edit,
                        contentDescription = "Toggle Mixtape Design",
                        tint = RetroSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (showAddMixtapeForm) "CLOSE" else "NEW MIXTAPE",
                        color = RetroTextPrimary,
                        fontSize = 11.sp,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Animated insertion forms
        AnimatedVisibility(
            visible = showAddTrackForm,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            AddTrackForm(
                onSave = { title, artist, genre, url ->
                    viewModel.addCustomTrack(title, artist, genre, url)
                    showAddTrackForm = false
                }
            )
        }

        AnimatedVisibility(
            visible = showAddMixtapeForm,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            AddMixtapeForm(
                allTracks = allTracks,
                onSave = { name, notes, colorHex, ids ->
                    viewModel.createMixtape(name, notes, colorHex, ids)
                    showAddMixtapeForm = false
                }
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Screen lists
        Box(modifier = Modifier.weight(1f)) {
            when (subTabSelection) {
                0 -> SongsSection(
                    tracks = allTracks,
                    activeTrack = activeTrack,
                    viewModel = viewModel
                )
                1 -> MixtapesSection(
                    mixtapes = mixtapes,
                    allTracks = allTracks,
                    viewModel = viewModel
                )
                2 -> SongsSection(
                    tracks = favorites,
                    activeTrack = activeTrack,
                    viewModel = viewModel
                )
            }
        }
    }
}

// === SONGS TAB SECTION ===
@Composable
fun SongsSection(
    tracks: List<TrackEntity>,
    activeTrack: TrackEntity?,
    viewModel: RetroViperViewModel
) {
    if (tracks.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "📭 Grid Single Empty",
                    color = RetroTextSecondary,
                    fontSize = 13.sp,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                )
                Text(
                    text = "Add custom streams or favor a track!",
                    color = RetroMutedPurple,
                    fontSize = 11.sp,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(tracks) { track ->
                val isActive = activeTrack?.id == track.id
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isActive) RetroPrimary.copy(alpha = 0.1f) else RetroSurface)
                        .border(
                            width = 1.dp,
                            color = if (isActive) RetroPrimary else RetroMutedPurple,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { viewModel.selectTrack(track) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(
                                color = if (track.isFavorite) RetroSecondary.copy(alpha = 0.2f) else RetroBackground,
                                shape = RoundedCornerShape(6.dp)
                            )
                            .border(
                                1.dp,
                                if (track.isFavorite) RetroSecondary else RetroMutedPurple,
                                RoundedCornerShape(6.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isActive) "⚡" else "📼",
                            color = if (isActive) RetroPrimary else if (track.isFavorite) RetroSecondary else RetroTextSecondary,
                            fontSize = 14.sp
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            color = if (isActive) RetroPrimary else RetroTextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                        )
                        Text(
                            text = track.artist,
                            color = RetroTextSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                        )
                    }

                    // Favorite toggler
                    IconButton(
                        onClick = { viewModel.toggleFavorite(track.id, !track.isFavorite) },
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("fav_btn_${track.id}")
                    ) {
                        Icon(
                            imageVector = if (track.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (track.isFavorite) RetroSecondary else RetroTextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

// === MIXTAPES TAB SECTION ===
@Composable
fun MixtapesSection(
    mixtapes: List<MixtapeEntity>,
    allTracks: List<TrackEntity>,
    viewModel: RetroViperViewModel
) {
    if (mixtapes.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "📂 No mixtapes recorded",
                    color = RetroTextSecondary,
                    fontSize = 13.sp,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                )
                Text(
                    text = "Save custom ribbon mixes above!",
                    color = RetroMutedPurple,
                    fontSize = 11.sp,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(mixtapes) { tape ->
                val tapeColor = safeParseColor(tape.tapeColorHex)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            tapeColor,
                            RoundedCornerShape(12.dp)
                        )
                        .clickable {
                            // Extract track IDs and compile mixtape playqueue!
                            val idList = tape.trackIdsCsv.split(",")
                                .mapNotNull { it.trim().toLongOrNull() }
                            val compiledTracks = allTracks.filter { idList.contains(it.id) }
                            if (compiledTracks.isNotEmpty()) {
                                viewModel.selectTrack(compiledTracks.first())
                            }
                        },
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = RetroSurface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tape.name.uppercase(),
                                    color = tapeColor,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Handwritten note on tape liner:",
                                    color = RetroTextSecondary,
                                    fontSize = 10.sp,
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }

                            IconButton(
                                onClick = { viewModel.deleteMixtape(tape) },
                                modifier = Modifier
                                    .size(24.dp)
                                    .testTag("del_mixtapes_${tape.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "Delete tape",
                                    tint = RetroSecondary.copy(alpha = 0.5f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        // Tape liners
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                                .background(RetroBackground, RoundedCornerShape(6.dp))
                                .border(1.dp, RetroMutedPurple, RoundedCornerShape(6.dp))
                                .padding(10.dp)
                        ) {
                            Text(
                                text = if (tape.notes.isNotEmpty()) tape.notes else "Custom Mixtape - No liner written yet.",
                                color = RetroTextPrimary,
                                fontSize = 11.sp,
                                style = androidx.compose.ui.text.TextStyle(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val trackCount = tape.trackIdsCsv.split(",").filter { it.isNotEmpty() }.size
                            Text(
                                text = "📼 CHANNELS: $trackCount TRACKS",
                                color = RetroYellow,
                                fontSize = 11.sp,
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "PLAY MIX ",
                                    color = tapeColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                                )
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = "Play Mixtape Queue",
                                    tint = tapeColor,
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

// === FORM FOR ADDING INDIVIDUAL STREAM TRACKS ===
@Composable
fun AddTrackForm(
    onSave: (String, String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var artist by remember { mutableStateOf("") }
    var genre by remember { mutableStateOf("Synthwave") }
    var url by remember { mutableStateOf("") }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.5.dp, RetroPrimary, RoundedCornerShape(12.dp))
            .padding(bottom = 12.dp),
        colors = CardDefaults.cardColors(containerColor = RetroBackground)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "📼 DESIGN NEW TAPE TRACK SINGLE",
                color = RetroPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                modifier = Modifier.padding(bottom = 10.dp)
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Track Title", color = RetroTextSecondary, fontSize = 11.sp) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = RetroPrimary,
                    unfocusedBorderColor = RetroMutedPurple,
                    focusedLabelColor = RetroPrimary,
                    focusedTextColor = RetroTextPrimary,
                    unfocusedTextColor = RetroTextPrimary
                ),
                textStyle = LocalTextStyle.current.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, fontSize = 12.sp),
                modifier = Modifier.fillMaxWidth().testTag("add_track_title").padding(bottom = 6.dp)
            )

            OutlinedTextField(
                value = artist,
                onValueChange = { artist = it },
                label = { Text("Artist Brand", color = RetroTextSecondary, fontSize = 11.sp) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = RetroPrimary,
                    unfocusedBorderColor = RetroMutedPurple,
                    focusedLabelColor = RetroPrimary,
                    focusedTextColor = RetroTextPrimary,
                    unfocusedTextColor = RetroTextPrimary
                ),
                textStyle = LocalTextStyle.current.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, fontSize = 12.sp),
                modifier = Modifier.fillMaxWidth().testTag("add_track_artist").padding(bottom = 6.dp)
            )

            OutlinedTextField(
                value = url,
                onValueChange = { url = it },
                label = { Text("MP3 Stream StreamUrl", color = RetroTextSecondary, fontSize = 11.sp) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = RetroPrimary,
                    unfocusedBorderColor = RetroMutedPurple,
                    focusedLabelColor = RetroPrimary,
                    focusedTextColor = RetroTextPrimary,
                    unfocusedTextColor = RetroTextPrimary
                ),
                textStyle = LocalTextStyle.current.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, fontSize = 12.sp),
                modifier = Modifier.fillMaxWidth().testTag("add_track_url").padding(bottom = 12.dp)
            )

            Button(
                onClick = {
                    if (title.isNotEmpty() && url.isNotEmpty()) {
                        val finalArtist = if (artist.isEmpty()) "Unknown DJ" else artist
                        onSave(title, finalArtist, genre, url)
                        title = ""
                        artist = ""
                        url = ""
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("submit_add_track"),
                colors = ButtonDefaults.buttonColors(containerColor = RetroPrimary)
            ) {
                Text(
                    text = "SAVE STREAM SINGLE",
                    color = RetroBackground,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                )
            }
        }
    }
}

// === FORM FOR WRITING CUSTOM MIXTAPES ===
@Composable
fun AddMixtapeForm(
    allTracks: List<TrackEntity>,
    onSave: (String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var selectedColorIndex by remember { mutableStateOf(0) }
    val colorsList = listOf("#FF2D78", "#00FFCC", "#FFD700", "#B5451B", "#9933FF")
    
    val checkedTracksState = remember { mutableStateMapOf<Long, Boolean>() }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.5.dp, RetroSecondary, RoundedCornerShape(12.dp))
            .padding(bottom = 12.dp),
        colors = CardDefaults.cardColors(containerColor = RetroBackground)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "📼 DESIGN CUSTOM MIXTAPE (C-60)",
                color = RetroSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Mixtape Ribbon Name", color = RetroTextSecondary, fontSize = 11.sp) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = RetroSecondary,
                    unfocusedBorderColor = RetroMutedPurple,
                    focusedLabelColor = RetroSecondary,
                    focusedTextColor = RetroTextPrimary,
                    unfocusedTextColor = RetroTextPrimary
                ),
                textStyle = LocalTextStyle.current.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, fontSize = 12.sp),
                modifier = Modifier.fillMaxWidth().testTag("add_mixtape_name").padding(bottom = 6.dp)
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Liner Notes (Handwritten memo)", color = RetroTextSecondary, fontSize = 11.sp) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = RetroSecondary,
                    unfocusedBorderColor = RetroMutedPurple,
                    focusedLabelColor = RetroSecondary,
                    focusedTextColor = RetroTextPrimary,
                    unfocusedTextColor = RetroTextPrimary
                ),
                textStyle = LocalTextStyle.current.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, fontSize = 12.sp),
                modifier = Modifier.fillMaxWidth().testTag("add_mixtape_notes").padding(bottom = 8.dp)
            )

            // Tape ribbon casing styling color picker
            Text(
                text = "SELECT CASSETTE SHELL COLOR Accent",
                color = RetroTextSecondary,
                fontSize = 10.sp,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                modifier = Modifier.padding(bottom = 4.dp)
            )

            Row(
                modifier = Modifier.padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                colorsList.forEachIndexed { idx, hex ->
                    val color = safeParseColor(hex)
                    val isSel = selectedColorIndex == idx
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .background(color, RoundedCornerShape(4.dp))
                            .border(
                                width = if (isSel) 2.dp else 0.dp,
                                color = if (isSel) RetroTextPrimary else Color.Transparent,
                                shape = RoundedCornerShape(4.dp)
                            )
                            .clickable { selectedColorIndex = idx }
                    )
                }
            }

            // Track selection checkboxes list
            Text(
                text = "SELECT TRACKS TO SAVE ON MIXTAPES",
                color = RetroTextSecondary,
                fontSize = 10.sp,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                modifier = Modifier.padding(bottom = 4.dp)
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(96.dp)
                    .background(RetroSurface, RoundedCornerShape(6.dp))
                    .border(1.dp, RetroMutedPurple, RoundedCornerShape(6.dp))
                    .padding(6.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Column {
                    allTracks.forEach { track ->
                        val isChecked = checkedTracksState[track.id] ?: false
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { checkedTracksState[track.id] = !isChecked }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { checkedTracksState[track.id] = it },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = RetroSecondary,
                                    uncheckedColor = RetroTextSecondary
                                )
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = track.title,
                                color = RetroTextPrimary,
                                fontSize = 11.sp,
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Button(
                onClick = {
                    if (name.isNotEmpty()) {
                        val checkedIds = checkedTracksState.filter { it.value }.keys.joinToString(",")
                        onSave(name, notes, colorsList[selectedColorIndex], checkedIds)
                        name = ""
                        notes = ""
                        checkedTracksState.clear()
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("submit_add_mixtape"),
                colors = ButtonDefaults.buttonColors(containerColor = RetroSecondary)
            ) {
                Text(
                    text = "SAVE & CUT MIXTAPE",
                    color = RetroBackground,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                )
            }
        }
    }
}
