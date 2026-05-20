package com.example.data.repository

import android.content.Context
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.os.Build
import android.util.Log
import com.example.data.db.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

class PlaybackRepository(
    private val context: Context,
    private val trackDao: TrackDao,
    private val mixtapeDao: MixtapeDao,
    private val djLogDao: DjLogDao
) {
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var mediaPlayer: MediaPlayer? = null

    // Flows for current playback state
    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentTrack = MutableStateFlow<TrackEntity?>(null)
    val currentTrack: StateFlow<TrackEntity?> = _currentTrack.asStateFlow()

    private val _currentPosition = MutableStateFlow(0L)
    val currentPosition: StateFlow<Long> = _currentPosition.asStateFlow()

    private val _duration = MutableStateFlow(0L)
    val duration: StateFlow<Long> = _duration.asStateFlow()

    private val _tapeSpeed = MutableStateFlow(1.0f)
    val tapeSpeed: StateFlow<Float> = _tapeSpeed.asStateFlow()

    private val _vuLevels = MutableStateFlow(FloatArray(16) { 0.0f })
    val vuLevels: StateFlow<FloatArray> = _vuLevels.asStateFlow()

    // Playlist or Queue management
    private var playlistQueue = listOf<TrackEntity>()
    private var currentQueueIndex = 0

    // Database Flows
    val allTracks: Flow<List<TrackEntity>> = trackDao.getAllTracks()
    val favoriteTracks: Flow<List<TrackEntity>> = trackDao.getFavoriteTracks()
    val allMixtapes: Flow<List<MixtapeEntity>> = mixtapeDao.getAllMixtapes()
    val allDjLogs: Flow<List<DjLogEntity>> = djLogDao.getAllLogs()

    init {
        // Seed default tracks on startup if empty
        scope.launch(Dispatchers.IO) {
            trackDao.getAllTracks().first().let { list ->
                if (list.isEmpty()) {
                    seedDefaultTracks()
                }
            }
        }

        // Periodically update playback progress and simulate VU meter frequencies
        scope.launch {
            while (true) {
                delay(80)
                if (_isPlaying.value) {
                    mediaPlayer?.let { mp ->
                        try {
                            _currentPosition.value = mp.currentPosition.toLong()
                            _duration.value = mp.duration.toLong()
                        } catch (e: Exception) {
                            // ignore in transition state
                        }
                    }
                    // Generate pulsating reactive VU meter channels based on volume, current position, and speed
                    val baseFactor = 40f + (java.lang.System.currentTimeMillis() % 1000) / 100f
                    val newLevels = FloatArray(16) { i ->
                        val speedEffect = _tapeSpeed.value
                        val base = kotlin.math.sin((i.toDouble() + (java.lang.System.currentTimeMillis() / 200.0) * speedEffect)) * 0.4 + 0.5
                        val noise = (kotlin.random.Random.nextFloat() * 0.25f)
                        val value = (base.toFloat() + noise).coerceIn(0.01f, 1.0f)
                        // peak accent towards higher spectrum or lower spectrum based on index
                        if (i in 4..11) value * 0.95f else value * 0.8f
                    }
                    _vuLevels.value = newLevels
                } else {
                    // Decay VU meter levels smoothly when paused
                    val current = _vuLevels.value
                    var hasNonZero = false
                    val newLevels = FloatArray(16) { i ->
                        val decayed = (current[i] * 0.75f).coerceIn(0.0f, 1.0f)
                        if (decayed > 0.05f) hasNonZero = true
                        if (decayed < 0.01f) 0.0f else decayed
                    }
                    if (hasNonZero) {
                        _vuLevels.value = newLevels
                    } else {
                        // Only allocate and update if the current levels are not already all zero!
                        if (_vuLevels.value.any { it != 0.0f }) {
                            _vuLevels.value = FloatArray(16) { 0.0f }
                        }
                    }
                }
            }
        }
    }

    private suspend fun seedDefaultTracks() {
        val defaults = listOf(
            TrackEntity(
                title = "Starfighter Neon",
                artist = "Laserhawk '84",
                album = "Cruising No-Man's Land",
                durationSeconds = 302,
                streamUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3",
                genre = "Synthwave",
                releaseYear = "1984"
            ),
            TrackEntity(
                title = "Viper Highway",
                artist = "Sunset Overdrive",
                album = "Grid Sector Omega",
                durationSeconds = 344,
                streamUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-3.mp3",
                genre = "Outrun",
                releaseYear = "1988"
            ),
            TrackEntity(
                title = "Chrome Horizon",
                artist = "Vector Force",
                album = "Pixelated dreams",
                durationSeconds = 302,
                streamUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-5.mp3",
                genre = "Vaporwave",
                releaseYear = "1992"
            ),
            TrackEntity(
                title = "Hyper Midnight",
                artist = "Gridrunner",
                album = "Neon Docks",
                durationSeconds = 318,
                streamUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-8.mp3",
                genre = "Chiptune",
                releaseYear = "1989"
            ),
            TrackEntity(
                title = "Dreamwave Sunset",
                artist = "Neon Cobra",
                album = "Cassette Memories",
                durationSeconds = 290,
                streamUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-10.mp3",
                genre = "Dreamwave",
                releaseYear = "1987"
            )
        )
        trackDao.insertAllTracks(defaults)
    }

    fun playTrack(track: TrackEntity, customQueue: List<TrackEntity> = emptyList()) {
        if (customQueue.isNotEmpty()) {
            playlistQueue = customQueue
            currentQueueIndex = customQueue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        } else {
            // Use standard list
            scope.launch(Dispatchers.IO) {
                val currentList = trackDao.getAllTracks().first()
                playlistQueue = currentList
                currentQueueIndex = currentList.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
            }
        }
        playWithUrl(track)
    }

    private fun playWithUrl(track: TrackEntity) {
        scope.launch {
            try {
                mediaPlayer?.release()
                _isPlaying.value = false
                _currentTrack.value = track

                mediaPlayer = MediaPlayer().apply {
                    setDataSource(track.streamUrl)
                    prepareAsync()
                    setOnPreparedListener { mp ->
                        applyPitchSpeed()
                        mp.start()
                        _isPlaying.value = true
                        _duration.value = mp.duration.toLong()
                    }
                    setOnCompletionListener {
                        playNext()
                    }
                    setOnErrorListener { _, what, extra ->
                        Log.e("RetroGroove", "MediaPlayer Error: what=$what, extra=$extra")
                        _isPlaying.value = false
                        true
                    }
                }
            } catch (e: Exception) {
                Log.e("RetroGroove", "Error initializing play: ${e.message}")
            }
        }
    }

    fun togglePlayPause() {
        val mp = mediaPlayer
        if (mp != null) {
            try {
                if (mp.isPlaying) {
                    mp.pause()
                    _isPlaying.value = false
                } else {
                    applyPitchSpeed()
                    mp.start()
                    _isPlaying.value = true
                }
            } catch (e: Exception) {
                Log.e("RetroGroove", "TogglePlayPause Error: ${e.message}")
            }
        } else {
            // Play first track if nothing is loaded yet
            scope.launch {
                val list = trackDao.getAllTracks().first()
                if (list.isNotEmpty()) {
                    playTrack(list.first())
                }
            }
        }
    }

    fun playNext() {
        if (playlistQueue.isEmpty()) return
        currentQueueIndex = (currentQueueIndex + 1) % playlistQueue.size
        playWithUrl(playlistQueue[currentQueueIndex])
    }

    fun playPrevious() {
        if (playlistQueue.isEmpty()) return
        currentQueueIndex = if (currentQueueIndex > 0) currentQueueIndex - 1 else playlistQueue.size - 1
        playWithUrl(playlistQueue[currentQueueIndex])
    }

    fun seekTo(positionMs: Long) {
        mediaPlayer?.let { mp ->
            try {
                mp.seekTo(positionMs.toInt())
                _currentPosition.value = positionMs
            } catch (e: Exception) {
                Log.e("RetroGroove", "SeekTo error: ${e.message}")
            }
        }
    }

    fun setTapePitch(speed: Float) {
        _tapeSpeed.value = speed
        applyPitchSpeed()
    }

    private fun applyPitchSpeed() {
        val mp = mediaPlayer ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                if (mp.isPlaying) {
                    val params = PlaybackParams().setSpeed(_tapeSpeed.value)
                    mp.setPlaybackParams(params)
                }
            } catch (e: Exception) {
                Log.e("RetroGroove", "Failed applying playback params: ${e.message}")
            }
        }
    }

    // Database Mutations
    suspend fun toggleFavorite(trackId: Long, isFav: Boolean) {
        trackDao.updateFavorite(trackId, isFav)
    }

    suspend fun addTrack(title: String, artist: String, genre: String, url: String) {
        trackDao.insertTrack(
            TrackEntity(
                title = title,
                artist = artist,
                album = "Cassette Single",
                durationSeconds = 180,
                streamUrl = url,
                genre = genre,
                releaseYear = "1990"
            )
        )
    }

    suspend fun createMixtape(name: String, notes: String, tapeColorHex: String, trackIdsCsv: String) {
        mixtapeDao.insertMixtape(
            MixtapeEntity(
                name = name,
                notes = notes,
                tapeColorHex = tapeColorHex,
                trackIdsCsv = trackIdsCsv
            )
        )
    }

    suspend fun deleteMixtape(mixtape: MixtapeEntity) {
        mixtapeDao.deleteMixtape(mixtape)
    }

    suspend fun insertDjLog(sender: String, message: String) {
        djLogDao.insertLog(DjLogEntity(sender = sender, message = message))
    }

    suspend fun clearDjLogs() {
        djLogDao.deleteAll()
    }
}
