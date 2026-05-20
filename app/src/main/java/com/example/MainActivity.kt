package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import com.example.data.db.AppDatabase
import com.example.data.network.GeminiClient
import com.example.data.repository.PlaybackRepository
import com.example.data.repository.SpotifyRepository
import com.example.ui.RetroGrooveApp
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.RetroViperViewModel
import com.example.ui.viewmodel.RetroViperViewModelFactory

class MainActivity : ComponentActivity() {
    private lateinit var viewModel: RetroViperViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // 1. Initialize modern database systems and handlers
        val database = AppDatabase.getInstance(applicationContext)
        val trackDao = database.trackDao()
        val mixtapeDao = database.mixtapeDao()
        val djLogDao = database.djLogDao()

        val playbackRepository = PlaybackRepository(
            context = applicationContext,
            trackDao = trackDao,
            mixtapeDao = mixtapeDao,
            djLogDao = djLogDao
        )

        val geminiClient = GeminiClient()
        val spotifyRepository = SpotifyRepository(applicationContext, playbackRepository)

        // 2. Instantiate central RetroViper ViewModel holding all screen states
        val viewModelFactory = RetroViperViewModelFactory(
            application = application,
            playbackRepository = playbackRepository,
            geminiClient = geminiClient,
            spotifyRepository = spotifyRepository
        )
        viewModel = ViewModelProvider(this, viewModelFactory)[RetroViperViewModel::class.java]

        // Handle early deep links if app launched via callback
        handleSpotifyIntent(intent)

        enableEdgeToEdge()
        
        setContent {
            MyApplicationTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    RetroGrooveApp(
                        viewModel = viewModel,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (::viewModel.isInitialized) {
            handleSpotifyIntent(intent)
        }
    }

    private fun handleSpotifyIntent(intent: android.content.Intent?) {
        val uri = intent?.data
        if (uri != null && uri.toString().startsWith("retrogroove://spotify-callback")) {
            val code = uri.getQueryParameter("code")
            if (code != null) {
                viewModel.handleSpotifyAuthCode(code)
            }
        }
    }
}
