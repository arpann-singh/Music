package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.db.*
import com.example.data.network.GeminiClient
import com.example.data.repository.PlaybackRepository
import com.example.data.repository.SpotifyRepository
import com.example.data.repository.SpotifyPlaylist
import com.example.data.repository.SpotifyTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class RetroViperViewModel(
    application: Application,
    private val playbackRepository: PlaybackRepository,
    private val geminiClient: GeminiClient,
    val spotifyRepository: SpotifyRepository
) : AndroidViewModel(application) {

    // Active Navigation screen states: 0=DECK, 1=DJ, 2=TAPE LIBRARY, 3=FX EQUALIZER, 4=SPOTIFY LINK
    private val _activeTab = MutableStateFlow(0)
    val activeTab: StateFlow<Int> = _activeTab.asStateFlow()

    // Spotify connection states bridged from repository
    val isSpotifyConnected = spotifyRepository.isConnected
    val isSpotifySandbox = spotifyRepository.isSandboxMode
    val spotifyUserDisplayName = spotifyRepository.userDisplayName
    val spotifyUserPicUrl = spotifyRepository.userPicUrl
    val spotifyPlaylists = spotifyRepository.playlists
    val spotifySelectedTracks = spotifyRepository.selectedPlaylistTracks
    val isSpotifyLoading = spotifyRepository.isLoading
    val isSpotifyLiveSync = spotifyRepository.isLiveSyncActive

    // Screen-specific state bindings bridged reactive pipeline
    val isPlaying = combine(
        playbackRepository.isPlaying, 
        spotifyRepository.isLiveSyncActive, 
        spotifyRepository.liveIsPlaying
    ) { localPlaying, syncActive, spotifyPlaying ->
        if (syncActive) spotifyPlaying else localPlaying
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val currentTrack = combine(
        playbackRepository.currentTrack, 
        spotifyRepository.isLiveSyncActive, 
        spotifyRepository.liveTrackName, 
        spotifyRepository.liveArtistName
    ) { localTrack, syncActive, spotifyTitle, spotifyArtist ->
        if (syncActive && spotifyTitle.isNotEmpty()) {
            TrackEntity(
                id = -999L,
                title = spotifyTitle,
                artist = spotifyArtist,
                album = "Spotify Session",
                durationSeconds = (spotifyRepository.liveDurationMs.value / 1000).toInt(),
                streamUrl = "",
                isFavorite = false,
                genre = "Spotify Jam",
                releaseYear = "Live"
            )
        } else {
            localTrack
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val currentPosition = combine(
        playbackRepository.currentPosition, 
        spotifyRepository.isLiveSyncActive, 
        spotifyRepository.liveProgressMs
    ) { localPos, syncActive, spotifyPos ->
        if (syncActive) spotifyPos else localPos
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val duration = combine(
        playbackRepository.duration, 
        spotifyRepository.isLiveSyncActive, 
        spotifyRepository.liveDurationMs
    ) { localDur, syncActive, spotifyDur ->
        if (syncActive) spotifyDur else localDur
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val tapeSpeed = playbackRepository.tapeSpeed

    val vuLevels = combine(
        playbackRepository.vuLevels, 
        spotifyRepository.isLiveSyncActive, 
        spotifyRepository.liveIsPlaying
    ) { localVu, syncActive, spotifyPlaying ->
        if (syncActive && spotifyPlaying) {
            FloatArray(16) { i ->
                val base = kotlin.math.sin((i.toDouble() + (java.lang.System.currentTimeMillis() / 150.0))) * 0.45 + 0.5
                val noise = (kotlin.random.Random.nextFloat() * 0.3f)
                val valCombined = (base.toFloat() + noise).coerceIn(0.01f, 1.0f)
                if (i in 4..11) valCombined * 0.95f else valCombined * 0.8f
            }
        } else {
            localVu
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FloatArray(16) { 0f })

    // Database observation entries
    val allTracks = playbackRepository.allTracks.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val favoriteTracks = playbackRepository.favoriteTracks.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val mixtapes = playbackRepository.allMixtapes.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val djLogs = playbackRepository.allDjLogs.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Chat DJ input
    private val _chatInputText = MutableStateFlow("")
    val chatInputText: StateFlow<String> = _chatInputText.asStateFlow()

    private val _isDjTyping = MutableStateFlow(false)
    val isDjTyping: StateFlow<Boolean> = _isDjTyping.asStateFlow()

    // Sound FX Dials: 0 to 100 range states
    private val _bassDial = MutableStateFlow(75f)
    val bassDial: StateFlow<Float> = _bassDial.asStateFlow()

    private val _midDial = MutableStateFlow(50f)
    val midDial: StateFlow<Float> = _midDial.asStateFlow()

    private val _trebleDial = MutableStateFlow(60f)
    val trebleDial: StateFlow<Float> = _trebleDial.asStateFlow()

    private val _tapeHissEnabled = MutableStateFlow(true)
    val tapeHissEnabled: StateFlow<Boolean> = _tapeHissEnabled.asStateFlow()

    // Sleep Timer countdown
    private val _sleepMinutesLeft = MutableStateFlow(0)
    val sleepMinutesLeft: StateFlow<Int> = _sleepMinutesLeft.asStateFlow()

    // Visual preferences
    private val _crtOverlayOn = MutableStateFlow(true)
    val crtOverlayOn: StateFlow<Boolean> = _crtOverlayOn.asStateFlow()

    private val _visualizationMode = MutableStateFlow("CASSETTE") // "CASSETTE" or "VINYL"
    val visualizationMode: StateFlow<String> = _visualizationMode.asStateFlow()

    init {
        // Welcome message log from DJ
        viewModelScope.launch {
            delay(1000)
            trackDaoIsEmptyAndGreet()
        }

        // Sleep Timer task loop
        viewModelScope.launch {
            while (true) {
                delay(60000) // update minute-by-minute
                if (_sleepMinutesLeft.value > 0) {
                    _sleepMinutesLeft.value -= 1
                    if (_sleepMinutesLeft.value == 0) {
                        if (isPlaying.value) {
                            playbackRepository.togglePlayPause()
                        }
                        playbackRepository.insertDjLog("DJ_VIPER", "😴 [SLEEP TIMER] Sleep mode activated. Tape spooling has safely finished. Rest up on the cyber grid!")
                    }
                }
            }
        }
    }

    private suspend fun trackDaoIsEmptyAndGreet() {
        if (djLogs.value.isEmpty()) {
            playbackRepository.insertDjLog(
                sender = "DJ_VIPER",
                message = "📟 WELCOME listeners to RetroGroove FM! DJ Neon Viper here spinning classic cyber grids, synth loops, and lofi sunsets live on terminal deck. Pop a cassette spool in and tap play!"
            )
        }
    }

    fun selectTab(tabIndex: Int) {
        _activeTab.value = tabIndex
    }

    fun togglePlayPause() {
        playbackRepository.togglePlayPause()
    }

    fun playNext() {
        playbackRepository.playNext()
    }

    fun playPrevious() {
        playbackRepository.playPrevious()
    }

    fun seekTo(positionMs: Long) {
        playbackRepository.seekTo(positionMs)
    }

    fun setTapePitch(speed: Float) {
        playbackRepository.setTapePitch(speed)
    }

    fun toggleFavorite(trackId: Long, isFav: Boolean) {
        viewModelScope.launch {
            playbackRepository.toggleFavorite(trackId, isFav)
        }
    }

    fun selectTrack(track: TrackEntity) {
        playbackRepository.playTrack(track)
    }

    fun setVisualizationMode(mode: String) {
        _visualizationMode.value = mode
    }

    // DJ chat methods
    fun updateChatInput(text: String) {
        _chatInputText.value = text
    }

    fun sendChatToDj() {
        val message = _chatInputText.value.trim()
        if (message.isEmpty()) return

        viewModelScope.launch {
            _chatInputText.value = ""
            playbackRepository.insertDjLog("USER", message)
            _isDjTyping.value = true

            val reply = geminiClient.talkToDj(message)
            _isDjTyping.value = false
            playbackRepository.insertDjLog("DJ_VIPER", reply)
        }
    }

    fun clearDjLogs() {
        viewModelScope.launch {
            playbackRepository.clearDjLogs()
            playbackRepository.insertDjLog("DJ_VIPER", "📼 Console history cleared. DJ Neon Viper is back on a fresh ribbon!")
        }
    }

    // Equalizer dials setting
    fun updateBass(value: Float) = _bassDial.update { value }
    fun updateMid(value: Float) = _midDial.update { value }
    fun updateTreble(value: Float) = _trebleDial.update { value }

    fun selectEqPreset(preset: String) {
        when (preset) {
            "CHILL" -> {
                _bassDial.value = 85f
                _midDial.value = 40f
                _trebleDial.value = 50f
                playbackRepository.setTapePitch(0.85f) // Warm slowed vapor chill look
            }
            "OUTRUN" -> {
                _bassDial.value = 90f
                _midDial.value = 65f
                _trebleDial.value = 80f
                playbackRepository.setTapePitch(1.15f) // Sped-up gridrun energy
            }
            "FLAT" -> {
                _bassDial.value = 50f
                _midDial.value = 50f
                _trebleDial.value = 50f
                playbackRepository.setTapePitch(1.0f)
            }
            "LOFI" -> {
                _bassDial.value = 75f
                _midDial.value = 80f
                _trebleDial.value = 30f // High-frequency cutoff
                playbackRepository.setTapePitch(0.9f)
            }
        }
    }

    // Toggle FX features
    fun setTapeHiss(enabled: Boolean) {
        _tapeHissEnabled.value = enabled
    }

    fun setCrtOverlay(enabled: Boolean) {
        _crtOverlayOn.value = enabled
    }

    fun setSleepTimer(minutes: Int) {
        _sleepMinutesLeft.value = minutes
        if (minutes > 0) {
            viewModelScope.launch {
                playbackRepository.insertDjLog("DJ_VIPER", "⏰ [TIMER ARMED] Retro sleep sequence set for $minutes minutes. System will spool down at terminal finish!")
            }
        }
    }

    // Mixtape customizer
    fun createMixtape(name: String, notes: String, colorHex: String, trackIdsCsv: String) {
        viewModelScope.launch {
            playbackRepository.createMixtape(name, notes, colorHex, trackIdsCsv)
        }
    }

    fun deleteMixtape(mixtape: MixtapeEntity) {
        viewModelScope.launch {
            playbackRepository.deleteMixtape(mixtape)
        }
    }

    fun addCustomTrack(title: String, artist: String, genre: String, url: String) {
        viewModelScope.launch {
            playbackRepository.addTrack(title, artist, genre, url)
        }
    }

    fun triggerAiPrompt(prompt: String) {
        _chatInputText.value = prompt
        sendChatToDj()
    }

    // Spotify client triggers
    fun isSpotifyKeysConfigured(): Boolean {
        return spotifyRepository.isConfigured()
    }

    fun startSpotifyConnectFlow(context: Context) {
        if (!isSpotifyKeysConfigured()) {
            return
        }
        try {
            val url = spotifyRepository.getAuthUrl()
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e("RetroViperViewModel", "Failed starting spotify web flow: ${e.message}")
        }
    }

    fun handleSpotifyAuthCode(code: String) {
        viewModelScope.launch {
            spotifyRepository.handleAuthCodeCallback(code)
        }
    }

    private suspend fun SpotifyRepository.handleAuthCodeCallback(code: String) {
        spotifyRepository.handleAuthCallback(code) { success ->
            viewModelScope.launch {
                if (success) {
                    playbackRepository.insertDjLog("DJ_VIPER", "🟢 [SPOTIFY LINK FIXED] Grid system fully online! DJ Neon Viper has calibrated telemetry directly with your Spotify space grids. Fire up the deck sync!")
                } else {
                    playbackRepository.insertDjLog("DJ_VIPER", "🔴 [LINK FAULT] BZZZ... Handshake authentication refused by Spotify mainframe. Recheck credentials or security protocols.")
                }
            }
        }
    }

    fun disconnectSpotify() {
        spotifyRepository.disconnect()
        viewModelScope.launch {
            playbackRepository.insertDjLog("DJ_VIPER", "🔌 [SYSTEM DECOUPLED] Spotify linkage powered down. Reverting to local tape database. Playback grids offline.")
        }
    }

    fun activateSpotifySandbox() {
        spotifyRepository.enableSandboxMode()
        viewModelScope.launch {
            playbackRepository.insertDjLog("DJ_VIPER", "🎮 [DEMO GRID ONLINE] Spotify Sandbox telemetry activated! Enjoy pre-loaded custom cyber retro playlists and mechanical live sync emulation.")
        }
    }

    fun toggleSpotifyLiveSync() {
        if (isSpotifyLiveSync.value) {
            spotifyRepository.disableLiveSync()
            viewModelScope.launch {
                playbackRepository.insertDjLog("DJ_VIPER", "⏸️ [SYNC PAUSED] Live player telemetry suspended. Spacing reels back to local drives.")
            }
        } else {
            if (!isSpotifyConnected.value) return
            spotifyRepository.enableLiveSync()
            viewModelScope.launch {
                playbackRepository.insertDjLog("DJ_VIPER", "⚡ [TELEMETRY GRIDLOCK] Spotify Live Sync active! Cassette reels, VU channels, and handwritten metadata labels are locking live to your stream!")
            }
        }
    }

    fun selectSpotifyPlaylist(playlistId: String) {
        spotifyRepository.loadPlaylistTracks(playlistId)
    }

    fun loadSpotifyTrackIntoTape(track: SpotifyTrack) {
        spotifyRepository.importTrackToLibrary(track)
        viewModelScope.launch {
            playbackRepository.insertDjLog("DJ_VIPER", "📼 [CASSETTE SPOOLED] Loaded ${track.name.uppercase()} by ${track.artist.uppercase()} directly onto ribbon reel! Telemetry loaded completely.")
        }
    }
}

class RetroViperViewModelFactory(
    private val application: Application,
    private val playbackRepository: PlaybackRepository,
    private val geminiClient: GeminiClient,
    private val spotifyRepository: SpotifyRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(RetroViperViewModel::class.java)) {
            return RetroViperViewModel(application, playbackRepository, geminiClient, spotifyRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
