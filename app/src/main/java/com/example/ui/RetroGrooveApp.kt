package com.example.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.CrtOverlay
import com.example.ui.screens.DeckPlayerScreen
import com.example.ui.screens.DjAssistantScreen
import com.example.ui.screens.EqualizerScreen
import com.example.ui.screens.TapeLibraryScreen
import com.example.ui.screens.SpotifyScreen
import com.example.ui.theme.*
import com.example.ui.viewmodel.RetroViperViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun RetroGrooveApp(
    viewModel: RetroViperViewModel,
    modifier: Modifier = Modifier
) {
    val activeTab by viewModel.activeTab.collectAsState()
    val crtOn by viewModel.crtOverlayOn.collectAsState()

    // Interactive UTC local timezone retro clock
    var utcTimeText by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        val formatter = SimpleDateFormat("HH:mm:ss 'UTC'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        while (true) {
            utcTimeText = formatter.format(Date())
            delay(1000)
        }
    }

    // LED Power Light indicator pulse animation
    val infiniteTransition = rememberInfiniteTransition(label = "powerLed")
    val ledAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ledAlpha"
    )

    val currentModeText = when (activeTab) {
        0 -> "MODE: CASSETTE"
        1 -> "MODE: DJ FM LINK"
        2 -> "MODE: TAPE LIBRARY"
        else -> "MODE: SOUND MIXER"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RetroBackground)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            topBar = {
                // Retro digital header with glowing clock & pulsing active led
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .border(1.5.dp, RetroPrimary, RoundedCornerShape(10.dp))
                        .background(RetroSurface)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "📼 RETROGROOVE",
                            color = RetroPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            text = currentModeText,
                            color = RetroTextSecondary,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            letterSpacing = 0.8.sp
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Ticking clock displaying UTC timestamp
                        Box(
                            modifier = Modifier
                                .background(Color.Black, RoundedCornerShape(6.dp))
                                .border(1.dp, RetroSecondary.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = utcTimeText.ifEmpty { "00:00:00 UTC" },
                                color = RetroSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                            )
                        }

                        // Glowing signal beacon / Active LED lamp power signal
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color.Black)
                                .border(1.dp, RetroMutedPurple, RoundedCornerShape(50)),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(RetroSecondary.copy(alpha = ledAlpha))
                            )
                        }
                    }
                }
            },
            bottomBar = {
                // Mechanical tape recorder style button tabs navigation bar!
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                        .border(1.5.dp, RetroMutedPurple, RoundedCornerShape(14.dp))
                        .background(RetroSurface, RoundedCornerShape(14.dp))
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val tabDetails = listOf(
                        TabItem("DECK", 0, RetroPrimary, "🎮"),
                        TabItem("DJ FM", 1, RetroSecondary, "🎙️"),
                        TabItem("LIBRARY", 2, RetroPrimary, "📂"),
                        TabItem("MIXER", 3, RetroYellow, "🎛️"),
                        TabItem("SPOTIFY", 4, Color(0xFF1DB954), "🎵")
                    )

                    tabDetails.forEach { tab ->
                        val isSelected = activeTab == tab.index
                        val boxBorderColor = if (isSelected) tab.color else Color.Transparent
                        val textAndIconColor = if (isSelected) tab.color else RetroTextSecondary

                        Box(
                            modifier = Modifier
                                .testTag("nav_tab_${tab.name.lowercase()}")
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) Color.Black.copy(alpha = 0.4f) else Color.Transparent)
                                .border(1.2.dp, boxBorderColor, RoundedCornerShape(10.dp))
                                .clickable { viewModel.selectTab(tab.index) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = tab.emoji,
                                    fontSize = 14.sp,
                                    modifier = Modifier.padding(bottom = 2.dp)
                                )
                                Text(
                                    text = tab.name,
                                    color = textAndIconColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Crossfade(
                targetState = activeTab,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                label = "screenSwap"
            ) { screenIndex ->
                when (screenIndex) {
                    0 -> DeckPlayerScreen(viewModel = viewModel)
                    1 -> DjAssistantScreen(viewModel = viewModel)
                    2 -> TapeLibraryScreen(viewModel = viewModel)
                    3 -> EqualizerScreen(viewModel = viewModel)
                    4 -> SpotifyScreen(viewModel = viewModel)
                }
            }
        }

        // Global CRT Screen Curved Overlay scanline filter (draws on top of Scaffold content!)
        if (crtOn) {
            CrtOverlay(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(enabled = false) {}, // consume no clicks but overlay visually
                scanlineOpacity = 0.08f,
                flickerEnabled = true
            )
        }
    }
}

private data class TabItem(
    val name: String,
    val index: Int,
    val color: Color,
    val emoji: String
)
