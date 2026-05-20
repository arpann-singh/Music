package com.example.ui.screens

import androidx.compose.foundation.*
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.ui.viewmodel.RetroViperViewModel
import kotlin.math.roundToInt

@Composable
fun EqualizerScreen(
    viewModel: RetroViperViewModel,
    modifier: Modifier = Modifier
) {
    val bassVal by viewModel.bassDial.collectAsState()
    val midVal by viewModel.midDial.collectAsState()
    val trebleVal by viewModel.trebleDial.collectAsState()
    val tapeHiss by viewModel.tapeHissEnabled.collectAsState()
    val crtOverlayOn by viewModel.crtOverlayOn.collectAsState()
    val sleepTimerRemaining by viewModel.sleepMinutesLeft.collectAsState()

    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(14.dp)
            .verticalScroll(scrollState),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Mixer Section Header
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, RetroYellow.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
            colors = CardDefaults.cardColors(containerColor = RetroSurface)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "📟 AMPLIFIER DECK EQ-88",
                    color = RetroYellow,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                )
                Text(
                    text = "Acoustic synthesizer tape parameter controls",
                    color = RetroTextSecondary,
                    fontSize = 10.sp,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Three high-fidelity EQ sliding panels
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                .border(1.dp, RetroMutedPurple, RoundedCornerShape(12.dp))
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            // Bass Column
            EqSliderColumn(
                label = "BASS",
                value = bassVal,
                tint = RetroPrimary,
                onValueChange = { viewModel.updateBass(it) },
                modifier = Modifier.testTag("eq_bass_slider")
            )

            // Mid Column
            EqSliderColumn(
                label = "MID",
                value = midVal,
                tint = RetroYellow,
                onValueChange = { viewModel.updateMid(it) },
                modifier = Modifier.testTag("eq_mid_slider")
            )

            // Treble Column
            EqSliderColumn(
                label = "TREBLE",
                value = trebleVal,
                tint = RetroSecondary,
                onValueChange = { viewModel.updateTreble(it) },
                modifier = Modifier.testTag("eq_treble_slider")
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Equalizer Pre-configured Acoustic Presets
        Text(
            text = "SYNTH ACOUSTIC PRESETS",
            color = RetroPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 2.dp, bottom = 6.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val presets = listOf("LOFI", "OUTRUN", "CHILL", "FLAT")
            presets.forEach { preset ->
                Button(
                    onClick = { viewModel.selectEqPreset(preset) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("preset_btn_$preset"),
                    colors = ButtonDefaults.buttonColors(containerColor = RetroSurface),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, RetroMutedPurple)
                ) {
                    Text(
                        text = preset,
                        color = RetroTextPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Hardware sliders details
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, RetroMutedPurple, RoundedCornerShape(12.dp)),
            colors = CardDefaults.cardColors(containerColor = RetroSurface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
            ) {
                Text(
                    text = "LOFI FX CARTRIDGE CONFIG",
                    color = RetroSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                // Tape Hiss Switch
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "📼 SIMULATED TAPE HISS",
                            color = RetroTextPrimary,
                            fontSize = 12.sp,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Adds warm continuous background magnetic noise",
                            color = RetroTextSecondary,
                            fontSize = 10.sp,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                        )
                    }
                    Switch(
                        checked = tapeHiss,
                        onCheckedChange = { viewModel.setTapeHiss(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = RetroSecondary,
                            checkedTrackColor = RetroSecondary.copy(alpha = 0.4f),
                            uncheckedThumbColor = RetroMutedPurple,
                            uncheckedTrackColor = RetroSurface
                        ),
                        modifier = Modifier.testTag("eq_tape_hiss_switch")
                    )
                }

                Divider(color = RetroMutedPurple, modifier = Modifier.padding(vertical = 12.dp))

                // CRT Overlay Scanlines Switch
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "📺 CRT MONITOR SCANLINES",
                            color = RetroTextPrimary,
                            fontSize = 12.sp,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Renders physical horizontally moving scan lines",
                            color = RetroTextSecondary,
                            fontSize = 10.sp,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                        )
                    }
                    Switch(
                        checked = crtOverlayOn,
                        onCheckedChange = { viewModel.setCrtOverlay(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = RetroPrimary,
                            checkedTrackColor = RetroPrimary.copy(alpha = 0.4f),
                            uncheckedThumbColor = RetroMutedPurple,
                            uncheckedTrackColor = RetroSurface
                        ),
                        modifier = Modifier.testTag("eq_crt_switch")
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Sleep Timer Selection Block
        Text(
            text = "HARDWARE SLEEP TIMER SEQUENCE",
            color = RetroPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 2.dp, bottom = 6.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val timerMinutes = listOf(0, 15, 30, 45)
            timerMinutes.forEach { min ->
                val isSelected = sleepTimerRemaining == min
                val labelText = if (min == 0) "OFF" else "${min}M"
                
                Button(
                    onClick = { viewModel.setSleepTimer(min) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sleep_btn_$min"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSelected) RetroSecondary else RetroSurface
                    ),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (isSelected) RetroSecondary else RetroMutedPurple)
                ) {
                    Text(
                        text = labelText,
                        color = if (isSelected) RetroBackground else RetroTextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun EqSliderColumn(
    label: String,
    value: Float,
    tint: Color,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.width(72.dp)
    ) {
        Text(
            text = label,
            color = tint,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Render linear vertical mixer sliders
        Box(
            modifier = Modifier
                .height(140.dp)
                .width(28.dp),
            contentAlignment = Alignment.Center
        ) {
            // Slider line groove behind
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(4.dp)
                    .background(RetroMutedPurple, RoundedCornerShape(2.dp))
            )

            // Jetpack Slider in customized layout
            Slider(
                value = value,
                onValueChange = onValueChange,
                valueRange = 0f..100f,
                colors = SliderDefaults.colors(
                    thumbColor = tint,
                    activeTrackColor = Color.Transparent,
                    inactiveTrackColor = Color.Transparent
                ),
                // Rotates standard horizontal sliders 270 degrees to create custom vertical synthesizer mixer faders!
                modifier = Modifier.height(30.dp) // restricted height allows it to translate perfectly
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "${value.roundToInt()}%",
            color = RetroTextPrimary,
            fontSize = 11.sp,
            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
        )
    }
}
