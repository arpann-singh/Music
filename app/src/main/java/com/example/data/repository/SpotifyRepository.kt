package com.example.data.repository

import android.content.Context
import android.util.Base64
import android.util.Log
import com.example.BuildConfig
import com.example.data.db.TrackEntity
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

data class SpotifyPlaylist(
    val id: String,
    val name: String,
    val description: String,
    val imageUrl: String,
    val trackCount: Int
)

data class SpotifyTrack(
    val id: String,
    val name: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val imageUrl: String
)

class SpotifyRepository(
    private val context: Context,
    private val playbackRepository: PlaybackRepository
) {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val prefs = context.getSharedPreferences("retro_spotify_prefs", Context.MODE_PRIVATE)

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    // Environment variables from secrets panel
    val clientId: String = BuildConfig.SPOTIFY_CLIENT_ID
    val clientSecret: String = BuildConfig.SPOTIFY_CLIENT_SECRET

    // State flows
    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _isSandboxMode = MutableStateFlow(false)
    val isSandboxMode: StateFlow<Boolean> = _isSandboxMode.asStateFlow()

    private val _userDisplayName = MutableStateFlow("GRIDRUNNER")
    val userDisplayName: StateFlow<String> = _userDisplayName.asStateFlow()

    private val _userPicUrl = MutableStateFlow("")
    val userPicUrl: StateFlow<String> = _userPicUrl.asStateFlow()

    private val _playlists = MutableStateFlow<List<SpotifyPlaylist>>(emptyList())
    val playlists: StateFlow<List<SpotifyPlaylist>> = _playlists.asStateFlow()

    private val _selectedPlaylistTracks = MutableStateFlow<List<SpotifyTrack>>(emptyList())
    val selectedPlaylistTracks: StateFlow<List<SpotifyTrack>> = _selectedPlaylistTracks.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    // Live Spotify player sync stats
    private val _liveTrackName = MutableStateFlow("")
    val liveTrackName: StateFlow<String> = _liveTrackName.asStateFlow()

    private val _liveArtistName = MutableStateFlow("")
    val liveArtistName: StateFlow<String> = _liveArtistName.asStateFlow()

    private val _liveIsPlaying = MutableStateFlow(false)
    val liveIsPlaying: StateFlow<Boolean> = _liveIsPlaying.asStateFlow()

    private val _liveProgressMs = MutableStateFlow(0L)
    val liveProgressMs: StateFlow<Long> = _liveProgressMs.asStateFlow()

    private val _liveDurationMs = MutableStateFlow(0L)
    val liveDurationMs: StateFlow<Long> = _liveDurationMs.asStateFlow()

    private val _isLiveSyncActive = MutableStateFlow(false)
    val isLiveSyncActive: StateFlow<Boolean> = _isLiveSyncActive.asStateFlow()

    private var syncJob: Job? = null

    init {
        // Hydrate connection state from preferences
        val token = prefs.getString("access_token", null)
        val sandbox = prefs.getBoolean("sandbox_enabled", false)
        if (sandbox) {
            _isSandboxMode.value = true
            _isConnected.value = true
            loadSandboxData()
        } else if (token != null) {
            _isConnected.value = true
            loadRealSpotifyDetails()
        }
    }

    fun isConfigured(): Boolean {
        return clientId.isNotEmpty() && 
               clientId != "your_spotify_client_id" && 
               clientSecret.isNotEmpty() && 
               clientSecret != "your_spotify_client_secret"
    }

    fun getAuthUrl(): String {
        val redirectUri = "retrogroove://spotify-callback"
        val scopes = "user-read-playback-state user-modify-playback-state user-read-currently-playing playlist-read-private playlist-read-collaborative user-library-read"
        return "https://accounts.spotify.com/authorize?client_id=$clientId&response_type=code&redirect_uri=$redirectUri&scope=${scopes.replace(" ", "%20")}"
    }

    fun enableSandboxMode() {
        prefs.edit()
            .putBoolean("sandbox_enabled", true)
            .putString("access_token", "sandbox_token")
            .apply()
        _isSandboxMode.value = true
        _isConnected.value = true
        loadSandboxData()
    }

    fun disconnect() {
        prefs.edit()
            .remove("access_token")
            .remove("refresh_token")
            .remove("expires_at")
            .putBoolean("sandbox_enabled", false)
            .apply()
        
        _isConnected.value = false
        _isSandboxMode.value = false
        _userDisplayName.value = "GRIDRUNNER"
        _userPicUrl.value = ""
        _playlists.value = emptyList()
        _selectedPlaylistTracks.value = emptyList()
        disableLiveSync()
    }

    fun handleAuthCallback(code: String, onFinished: (Boolean) -> Unit) {
        _isLoading.value = true
        scope.launch {
            val success = exchangeCodeForToken(code)
            withContext(Dispatchers.Main) {
                _isLoading.value = false
                if (success) {
                    _isConnected.value = true
                    _isSandboxMode.value = false
                    loadRealSpotifyDetails()
                }
                onFinished(success)
            }
        }
    }

    private fun loadSandboxData() {
        _userDisplayName.value = "CYBER_NEST_USER"
        _userPicUrl.value = "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=200&q=80"
        
        _playlists.value = listOf(
            SpotifyPlaylist("pl_1", "Vaporwave Sunsets Vol. 1", "Chilled nostalgic 80s tape frequencies", "https://images.unsplash.com/photo-1515462277126-270d878326e5?auto=format&fit=crop&w=200&q=80", 12),
            SpotifyPlaylist("pl_2", "Outrun Gridrunner Anthems", "Pulsating high-tempo cyberpunk synthesized grids", "https://images.unsplash.com/photo-1550684848-fac1c5b4e853?auto=format&fit=crop&w=200&q=80", 8),
            SpotifyPlaylist("pl_3", "Lofi Sunset Drive-In", "Relaxed vintage cassettes from Tokyo 1988", "https://images.unsplash.com/photo-1518609878373-06d740f60d8b?auto=format&fit=crop&w=200&q=80", 15)
        )
    }

    private fun loadRealSpotifyDetails() {
        scope.launch {
            try {
                fetchUserProfile()
                fetchPlaylists()
            } catch (e: Exception) {
                Log.e("SpotifyRepository", "Failed loading details: ${e.message}")
            }
        }
    }

    fun loadPlaylistTracks(playlistId: String) {
        _isLoading.value = true
        scope.launch {
            if (_isSandboxMode.value) {
                delay(600)
                val tracks = when (playlistId) {
                    "pl_1" -> listOf(
                        SpotifyTrack("t_11", "Midnight Cruise", "Viper-84", "Sunset Ribbons", 210000, ""),
                        SpotifyTrack("t_12", "Tokyo Neon Sunset", "Lofi Shogun", "Nippon Sunset", 185000, ""),
                        SpotifyTrack("t_13", "VHS Glitch Memories", "Cyber Mall 1989", "Magnetic Ribbon", 240000, "")
                    )
                    "pl_2" -> listOf(
                        SpotifyTrack("t_21", "Laser Gridrunner", "Neon Thunder", "Vector Space", 195000, ""),
                        SpotifyTrack("t_22", "Turbo Drive 180", "Velocity-9", "Asphalt Cowboy", 172000, ""),
                        SpotifyTrack("t_23", "Outrun Cyberdome", "Future Cop", "Tokyo Grid", 222000, "")
                    )
                    else -> listOf(
                        SpotifyTrack("t_31", "Rainy Window Coffee", "Coffee Bar", "Lofi Beats", 160000, ""),
                        SpotifyTrack("t_32", "After-hours Vapor Station", "FM Receiver", "Dial Tone", 205000, "")
                    )
                }
                _selectedPlaylistTracks.value = tracks
                _isLoading.value = false
                return@launch
            }

            try {
                if (!ensureValidToken()) {
                    _isLoading.value = false
                    return@launch
                }
                val token = prefs.getString("access_token", "") ?: ""
                val request = Request.Builder()
                    .url("https://api.spotify.com/v1/playlists/$playlistId/tracks?limit=25")
                    .header("Authorization", "Bearer $token")
                    .get()
                    .build()

                okHttpClient.newCall(request).execute().use { response ->
                    val respStr = response.body?.string() ?: ""
                    if (response.isSuccessful) {
                        val json = JSONObject(respStr)
                        val items = json.getJSONArray("items")
                        val list = mutableListOf<SpotifyTrack>()
                        for (i in 0 until items.length()) {
                            val item = items.getJSONObject(i)
                            val trackObj = item.optJSONObject("track") ?: continue
                            val name = trackObj.getString("name")
                            val id = trackObj.getString("id")
                            val duration = trackObj.getLong("duration_ms")
                            
                            val artistsArr = trackObj.getJSONArray("artists")
                            val artist = if (artistsArr.length() > 0) artistsArr.getJSONObject(0).getString("name") else "Unknown"
                            
                            val albumObj = trackObj.getJSONObject("album")
                            val albumName = albumObj.getString("name")
                            val imagesArr = albumObj.getJSONArray("images")
                            val imgUrl = if (imagesArr.length() > 0) imagesArr.getJSONObject(0).getString("url") else ""
                            
                            list.add(SpotifyTrack(id, name, artist, albumName, duration, imgUrl))
                        }
                        _selectedPlaylistTracks.value = list
                    }
                }
            } catch (e: Exception) {
                Log.e("SpotifyRepository", "Load tracks fault: ${e.message}")
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun importTrackToLibrary(track: SpotifyTrack) {
        scope.launch {
            playbackRepository.addTrack(
                title = track.name,
                artist = track.artist,
                genre = "Spotify Import",
                url = "https://scummbar.com/mixtape/mp3/01%20Opening%20Themes%20-%20Introduction.mp3" // Aesthetic retro high-quality synth loop
            )
        }
    }

    fun enableLiveSync() {
        _isLiveSyncActive.value = true
        syncJob = scope.launch {
            var mockProgress = 0L
            while (isActive) {
                if (_isSandboxMode.value) {
                    // Simulate actively spinning playing status for sandbox
                    if (_liveTrackName.value.isEmpty()) {
                        _liveTrackName.value = "Cyber Gridrider"
                        _liveArtistName.value = "Vector Highway"
                        _liveIsPlaying.value = true
                        _liveDurationMs.value = 180000L
                        mockProgress = 23000L
                    }
                    if (_liveIsPlaying.value) {
                        mockProgress += 2000L
                        if (mockProgress >= _liveDurationMs.value) {
                            mockProgress = 0
                            _liveTrackName.value = if (_liveTrackName.value == "Cyber Gridrider") "Retro Sunsets" else "Cyber Gridrider"
                            _liveArtistName.value = if (_liveArtistName.value == "Vector Highway") "Lofi Sunset" else "Vector Highway"
                        }
                        _liveProgressMs.value = mockProgress
                    }
                } else {
                    pollCurrentlyPlaying()
                }
                delay(2000)
            }
        }
    }

    fun disableLiveSync() {
        _isLiveSyncActive.value = false
        syncJob?.cancel()
        syncJob = null
        _liveTrackName.value = ""
        _liveArtistName.value = ""
        _liveIsPlaying.value = false
        _liveProgressMs.value = 0L
        _liveDurationMs.value = 0L
    }

    private suspend fun pollCurrentlyPlaying() {
        try {
            if (!ensureValidToken()) return
            val token = prefs.getString("access_token", "") ?: ""
            val request = Request.Builder()
                .url("https://api.spotify.com/v1/me/player/currently-playing")
                .header("Authorization", "Bearer $token")
                .get()
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                if (response.code == 204) {
                    // Spotify is idle
                    return
                }
                val respStr = response.body?.string() ?: ""
                if (response.isSuccessful && respStr.isNotEmpty()) {
                    val json = JSONObject(respStr)
                    val isPlaying = json.getBoolean("is_playing")
                    val progressMs = json.getLong("progress_ms")
                    val itemObj = json.optJSONObject("item")
                    if (itemObj != null) {
                        val name = itemObj.getString("name")
                        val duration = itemObj.getLong("duration_ms")
                        val artistsArr = itemObj.getJSONArray("artists")
                        val artist = if (artistsArr.length() > 0) artistsArr.getJSONObject(0).getString("name") else "Unknown"

                        _liveTrackName.value = name
                        _liveArtistName.value = artist
                        _liveIsPlaying.value = isPlaying
                        _liveProgressMs.value = progressMs
                        _liveDurationMs.value = duration
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("SpotifyRepository", "Failed polling player: ${e.message}")
        }
    }

    private suspend fun fetchUserProfile() {
        if (_isSandboxMode.value) return
        try {
            if (!ensureValidToken()) return
            val token = prefs.getString("access_token", "") ?: ""
            val request = Request.Builder()
                .url("https://api.spotify.com/v1/me")
                .header("Authorization", "Bearer $token")
                .get()
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                val respStr = response.body?.string() ?: ""
                if (response.isSuccessful) {
                    val json = JSONObject(respStr)
                    val name = json.optString("display_name", "Spotify User")
                    _userDisplayName.value = name
                    
                    val images = json.optJSONArray("images")
                    if (images != null && images.length() > 0) {
                        _userPicUrl.value = images.getJSONObject(0).getString("url")
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("SpotifyRepository", "Failed fetching profile: ${e.message}")
        }
    }

    private suspend fun fetchPlaylists() {
        if (_isSandboxMode.value) return
        try {
            if (!ensureValidToken()) return
            val token = prefs.getString("access_token", "") ?: ""
            val request = Request.Builder()
                .url("https://api.spotify.com/v1/me/playlists?limit=20")
                .header("Authorization", "Bearer $token")
                .get()
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                val respStr = response.body?.string() ?: ""
                if (response.isSuccessful) {
                    val json = JSONObject(respStr)
                    val items = json.getJSONArray("items")
                    val list = mutableListOf<SpotifyPlaylist>()
                    for (i in 0 until items.length()) {
                        val item = items.getJSONObject(i)
                        val id = item.getString("id")
                        val name = item.getString("name")
                        val description = item.optString("description", "No description")
                        
                        val tracksObj = item.getJSONObject("tracks")
                        val total = tracksObj.getInt("total")
                        
                        val imagesArr = item.getJSONArray("images")
                        val imgUrl = if (imagesArr.length() > 0) imagesArr.getJSONObject(0).getString("url") else ""
                        list.add(SpotifyPlaylist(id, name, description, imgUrl, total))
                    }
                    _playlists.value = list
                }
            }
        } catch (e: Exception) {
            Log.e("SpotifyRepository", "Failed loading playlists: ${e.message}")
        }
    }

    private suspend fun exchangeCodeForToken(code: String): Boolean = withContext(Dispatchers.IO) {
        val redirectUri = "retrogroove://spotify-callback"
        val basicAuth = Base64.encodeToString("$clientId:$clientSecret".toByteArray(), Base64.NO_WRAP)

        val formBody = FormBody.Builder()
            .add("grant_type", "authorization_code")
            .add("code", code)
            .add("redirect_uri", redirectUri)
            .build()

        val request = Request.Builder()
            .url("https://accounts.spotify.com/api/token")
            .header("Authorization", "Basic $basicAuth")
            .header("Content-Type", "application/x-www-form-urlencoded")
            .post(formBody)
            .build()

        try {
            okHttpClient.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string() ?: ""
                if (response.isSuccessful) {
                    val json = JSONObject(bodyStr)
                    val accessToken = json.getString("access_token")
                    val refreshToken = json.getString("refresh_token")
                    val expiresIn = json.getLong("expires_in")
                    val expiresAt = System.currentTimeMillis() + (expiresIn * 1000)

                    prefs.edit()
                        .putString("access_token", accessToken)
                        .putString("refresh_token", refreshToken)
                        .putLong("expires_at", expiresAt)
                        .putBoolean("sandbox_enabled", false)
                        .apply()
                    return@withContext true
                } else {
                    Log.e("SpotifyRepository", "Exchange token error: ${response.code} ${response.message} -- $bodyStr")
                }
            }
        } catch (e: Exception) {
            Log.e("SpotifyRepository", "Exchange connection fault: ${e.message}", e)
        }
        return@withContext false
    }

    private suspend fun ensureValidToken(): Boolean = withContext(Dispatchers.IO) {
        val expiresAt = prefs.getLong("expires_at", 0L)
        val refreshToken = prefs.getString("refresh_token", null)
        
        if (System.currentTimeMillis() >= expiresAt - (60 * 1000) && refreshToken != null) {
            return@withContext refreshAccessToken(refreshToken)
        }
        return@withContext prefs.contains("access_token")
    }

    private suspend fun refreshAccessToken(refreshToken: String): Boolean = withContext(Dispatchers.IO) {
        val basicAuth = Base64.encodeToString("$clientId:$clientSecret".toByteArray(), Base64.NO_WRAP)
        val formBody = FormBody.Builder()
            .add("grant_type", "refresh_token")
            .add("refresh_token", refreshToken)
            .build()

        val request = Request.Builder()
            .url("https://accounts.spotify.com/api/token")
            .header("Authorization", "Basic $basicAuth")
            .header("Content-Type", "application/x-www-form-urlencoded")
            .post(formBody)
            .build()

        try {
            okHttpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val json = JSONObject(response.body?.string() ?: "")
                    val accessToken = json.getString("access_token")
                    val expiresIn = json.getLong("expires_in")
                    val expiresAt = System.currentTimeMillis() + (expiresIn * 1000)

                    prefs.edit()
                        .putString("access_token", accessToken)
                        .putLong("expires_at", expiresAt)
                        .apply()
                    return@withContext true
                }
            }
        } catch (e: Exception) {
            Log.e("SpotifyRepository", "Failed to refresh token: ${e.message}")
        }
        return@withContext false
    }
}
