package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Send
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
import com.example.data.db.DjLogEntity
import com.example.ui.theme.*
import com.example.ui.viewmodel.RetroViperViewModel
import kotlinx.coroutines.launch

@Composable
fun DjAssistantScreen(
    viewModel: RetroViperViewModel,
    modifier: Modifier = Modifier
) {
    val logs by viewModel.djLogs.collectAsState()
    val chatInput by viewModel.chatInputText.collectAsState()
    val isTyping by viewModel.isDjTyping.collectAsState()

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    // Scroll to the latest log whenever messages are added
    LaunchedEffect(logs.size, isTyping) {
        if (logs.isNotEmpty()) {
            listState.animateScrollToItem(logs.size - 1)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(14.dp)
    ) {
        // DJ banner header description
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.5.dp, RetroSecondary.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
            colors = CardDefaults.cardColors(containerColor = RetroSurface)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Spinning indicator or microphone sign
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .background(RetroBackground, RoundedCornerShape(8.dp))
                        .border(1.dp, RetroPrimary, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "📻",
                        fontSize = 20.sp
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "DJ NEON VIPER",
                        color = RetroSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                    )
                    Text(
                        text = "Your 80s AI FM Disc Jockey on the line!",
                        color = RetroTextSecondary,
                        fontSize = 11.sp,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                    )
                }

                // Clear history button
                IconButton(
                    onClick = { viewModel.clearDjLogs() },
                    modifier = Modifier.testTag("clear_chat_history")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Clear,
                        contentDescription = "Clear radio history",
                        tint = RetroTextSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Chat messages log window (Terminal theme style)
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                .border(1.dp, RetroMutedPurple, RoundedCornerShape(12.dp))
                .padding(12.dp)
        ) {
            items(logs) { log ->
                LogItemRow(log = log)
                Spacer(modifier = Modifier.height(10.dp))
            }

            if (isTyping) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "VIPER IS DIALING... 📱",
                            color = RetroPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            modifier = Modifier
                                .background(RetroSurface, RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Fast recommendation action buttons chips
        Text(
            text = "QUICK DIAL ACTIONS",
            color = RetroPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
            modifier = Modifier.padding(start = 2.dp, bottom = 4.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuickChip(text = "📼 Cassette Trivia") {
                viewModel.triggerAiPrompt("Tell me some cool, vintage cassette tape or vinyl audio trivia!")
            }
            QuickChip(text = "🎵 Tape Suggestion") {
                viewModel.triggerAiPrompt("Suggest a rad mixtapes track listing for night cruising on the grid!")
            }
            QuickChip(text = "🎸 Neon 80s Quote") {
                viewModel.triggerAiPrompt("Give me a totally wild, nostalgic 1980s radio host liner!")
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Text input block (Command bar theme)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.5.dp, RetroPrimary, RoundedCornerShape(12.dp))
                .background(RetroBackground, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Neon cmd terminal cursor prompt green indicator
            Text(
                text = ">",
                color = RetroPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
            )
            Spacer(modifier = Modifier.width(8.dp))

            TextField(
                value = chatInput,
                onValueChange = { viewModel.updateChatInput(it) },
                placeholder = {
                    Text(
                        text = "Send message on the airwaves...",
                        color = RetroTextSecondary.copy(alpha = 0.5f),
                        fontSize = 12.sp,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_input_text_field"),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    focusedTextColor = RetroTextPrimary,
                    unfocusedTextColor = RetroTextPrimary
                ),
                textStyle = LocalTextStyle.current.copy(
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                    fontSize = 13.sp
                )
            )

            IconButton(
                onClick = { viewModel.sendChatToDj() },
                modifier = Modifier.testTag("send_chat_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Send,
                    contentDescription = "Transmit FM message",
                    tint = RetroPrimary
                )
            }
        }
    }
}

@Composable
fun LogItemRow(log: DjLogEntity) {
    val isSenderDj = log.sender == "DJ_VIPER"
    
    val bubbleColor = if (isSenderDj) RetroSurface else RetroMutedPurple.copy(alpha = 0.35f)
    val alignment = if (isSenderDj) Alignment.Start else Alignment.End
    val label = if (isSenderDj) "VIPER DECK 📻" else "LISTENER 🎧"
    val labelColor = if (isSenderDj) RetroPrimary else RetroSecondary

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        Text(
            text = label,
            color = labelColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
            modifier = Modifier.padding(bottom = 2.dp)
        )
        Box(
            modifier = Modifier
                .widthIn(max = 280.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 10.dp,
                        topEnd = 10.dp,
                        bottomStart = if (isSenderDj) 0.dp else 10.dp,
                        bottomEnd = if (isSenderDj) 10.dp else 0.dp
                    )
                )
                .background(bubbleColor)
                .border(
                    width = 1.dp,
                    color = if (isSenderDj) RetroPrimary.copy(alpha = 0.3f) else RetroSecondary.copy(alpha = 0.3f),
                    shape = RoundedCornerShape(
                        topStart = 10.dp,
                        topEnd = 10.dp,
                        bottomStart = if (isSenderDj) 0.dp else 10.dp,
                        bottomEnd = if (isSenderDj) 10.dp else 0.dp
                    )
                )
                .padding(10.dp)
        ) {
            Text(
                text = log.message,
                color = RetroTextPrimary,
                fontSize = 12.sp,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
fun QuickChip(
    text: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .border(1.dp, RetroPrimary.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
            .background(RetroSurface, RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = text,
            color = RetroTextPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
        )
    }
}
