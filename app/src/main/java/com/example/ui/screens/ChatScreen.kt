package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ChatMessage
import com.example.data.model.CompanionType
import com.example.ui.components.BottomPillInputBar
import com.example.ui.components.CompanionTopBar
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonWaveBackdrop
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassFill
import com.example.ui.theme.HindSiliguri
import com.example.ui.theme.IndigoPulse
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SoftMagenta
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun ChatScreen(
    companion: CompanionType,
    styleNote: String,
    messages: List<ChatMessage>,
    isSending: Boolean,
    onBack: () -> Unit,
    onSendMessage: (String) -> Unit,
    onReplayVoice: (ChatMessage) -> Unit,
    onOpenLiveVoice: () -> Unit,
    onOpenMemories: () -> Unit,
    onSwitchCompanion: (CompanionType) -> Unit,
    onClearChat: () -> Unit
) {
    var draftText by remember { mutableStateOf("") }
    var showOverflow by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    BackHandler { onBack() }

    LaunchedEffect(messages.size, isSending) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    NeonWaveBackdrop(glowColor = ElectricViolet, glowSecondary = NeonCyan) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CompanionTopBar(
                title = companion.displayName,
                subtitle = styleNote,
                onBackClick = onBack,
                actions = {
                    Box {
                        IconButton(
                            onClick = { showOverflow = true },
                            modifier = Modifier.testTag("chat_more_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreHoriz,
                                contentDescription = stringResource(R.string.cd_more),
                                tint = TextPrimary
                            )
                        }
                        DropdownMenu(
                            expanded = showOverflow,
                            onDismissRequest = { showOverflow = false },
                            containerColor = DeepNavy,
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            val other = if (companion == CompanionType.MAYA) CompanionType.SAMI else CompanionType.MAYA
                            DropdownMenuItem(
                                text = { Text("Switch to ${other.displayName}", color = TextPrimary) },
                                leadingIcon = { Icon(Icons.Rounded.SwapHoriz, null, tint = NeonCyan) },
                                onClick = {
                                    showOverflow = false
                                    onSwitchCompanion(other)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.quick_nav_memories), color = TextPrimary) },
                                leadingIcon = { Icon(Icons.Rounded.Psychology, null, tint = SoftMagenta) },
                                onClick = {
                                    showOverflow = false
                                    onOpenMemories()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.settings_clear_chat), color = TextPrimary) },
                                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = TextSecondary) },
                                onClick = {
                                    showOverflow = false
                                    onClearChat()
                                }
                            )
                        }
                    }
                }
            )

            if (messages.isEmpty() && !isSending) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    GlassCard(cornerRadius = 22.dp) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(30.dp)
                            )
                            Text(
                                text = stringResource(R.string.chat_empty_title),
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = HindSiliguri),
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = stringResource(R.string.chat_empty_sub),
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = HindSiliguri),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .widthIn(max = 600.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(
                        messages,
                        key = { index, msg -> msg.id.ifBlank { "pending_${index}_${msg.role}" } }
                    ) { _, msg ->
                        if (msg.fromUser) {
                            UserMessageBubble(msg)
                        } else {
                            AiMessageBubble(msg, onReplayVoice = { onReplayVoice(msg) })
                        }
                    }

                    if (isSending) {
                        item(key = "typing_indicator") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(start = 4.dp)
                            ) {
                                SparkleBadge()
                                GlassCard(cornerRadius = 18.dp) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(14.dp),
                                            strokeWidth = 2.dp,
                                            color = NeonCyan
                                        )
                                        Text(
                                            text = "${companion.displayName} লিখছে...",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = HindSiliguri),
                                            color = TextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            BottomPillInputBar(
                text = draftText,
                onTextChange = { draftText = it },
                onSendClick = {
                    val text = draftText.trim()
                    if (text.isNotEmpty()) {
                        draftText = ""
                        onSendMessage(text)
                    }
                },
                onMicClick = onOpenLiveVoice,
                onPlusClick = onOpenMemories,
                enabled = !isSending
            )
        }
    }
}

@Composable
private fun UserMessageBubble(msg: ChatMessage) {
    val timeText = formatBubbleTime(msg)
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.End
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 290.dp)
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 6.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(IndigoPulse, ElectricViolet, SoftMagenta.copy(alpha = 0.85f))
                    )
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                text = msg.text,
                style = MaterialTheme.typography.bodyLarge.copy(fontFamily = HindSiliguri),
                color = TextPrimary
            )
        }
        Spacer(Modifier.height(3.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = timeText,
                style = MaterialTheme.typography.labelSmall,
                color = TextTertiary
            )
            Icon(
                imageVector = Icons.Rounded.DoneAll,
                contentDescription = null,
                tint = NeonCyan,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun AiMessageBubble(
    msg: ChatMessage,
    onReplayVoice: () -> Unit
) {
    val timeText = formatBubbleTime(msg)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SparkleBadge()

        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.Start
        ) {
            GlassCard(
                modifier = Modifier.widthIn(max = 290.dp),
                cornerRadius = 20.dp,
                fillColor = GlassFill,
                borderColor = GlassBorder
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (msg.action.isNotBlank()) {
                        Text(
                            text = msg.parsedAction.captionBn,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = HindSiliguri,
                                fontStyle = FontStyle.Italic
                            ),
                            color = SoftMagenta.copy(alpha = 0.9f)
                        )
                    }
                    Text(
                        text = msg.text,
                        style = MaterialTheme.typography.bodyLarge.copy(fontFamily = HindSiliguri),
                        color = TextPrimary
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary,
                    modifier = Modifier.padding(start = 6.dp)
                )
                IconButton(
                    onClick = onReplayVoice,
                    modifier = Modifier.testTag("replay_voice_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = stringResource(R.string.cd_play_voice),
                        tint = NeonCyan.copy(alpha = 0.85f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SparkleBadge() {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(NeonCyan.copy(alpha = 0.28f), ElectricViolet.copy(alpha = 0.36f))
                )
            )
            .border(BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f)), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = NeonCyan,
            modifier = Modifier.size(15.dp)
        )
    }
}

private fun formatBubbleTime(msg: ChatMessage): String {
    val date = msg.createdAt?.toDate() ?: return "now"
    return SimpleDateFormat("h:mm a", Locale.getDefault()).format(date)
}
