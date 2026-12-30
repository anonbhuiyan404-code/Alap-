package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CompanionAction
import com.example.data.model.CompanionType
import com.example.ui.components.BottomPillInputBar
import com.example.ui.components.GlassCard
import com.example.ui.components.GlowIconBadge
import com.example.ui.components.NeonWaveBackdrop
import com.example.ui.components.SwirlingVoiceOrb
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.HindSiliguri
import com.example.ui.theme.MintCare
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.RoseBlush
import com.example.ui.theme.SoftMagenta
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private data class StarterPrompt(
    val titleRes: Int,
    val subRes: Int,
    val icon: ImageVector,
    val startColor: Color,
    val endColor: Color
)

@Composable
fun HomeHubScreen(
    companion: CompanionType,
    action: CompanionAction,
    memoryCount: Int,
    isSending: Boolean,
    onOpenSettings: () -> Unit,
    onOpenChat: () -> Unit,
    onOpenLiveVoice: () -> Unit,
    onOpenMemories: () -> Unit,
    onSendPrompt: (String) -> Unit
) {
    var draftText by remember { mutableStateOf("") }
    var showPlusMenu by remember { mutableStateOf(false) }

    val starters = remember {
        listOf(
            StarterPrompt(R.string.starter_1_title, R.string.starter_1_sub, Icons.Rounded.WbSunny, NeonCyan, ElectricViolet),
            StarterPrompt(R.string.starter_2_title, R.string.starter_2_sub, Icons.Rounded.Mood, SoftMagenta, ElectricViolet),
            StarterPrompt(R.string.starter_3_title, R.string.starter_3_sub, Icons.Rounded.Flag, MintCare, NeonCyan),
            StarterPrompt(R.string.starter_4_title, R.string.starter_4_sub, Icons.Rounded.FavoriteBorder, RoseBlush, ElectricViolet)
        )
    }

    NeonWaveBackdrop(
        glowColor = if (companion == CompanionType.MAYA) ElectricViolet else NeonCyan,
        glowSecondary = if (companion == CompanionType.MAYA) SoftMagenta else ElectricViolet
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar with quick navigation icons and top-right settings gear
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onOpenMemories,
                        modifier = Modifier.testTag("home_memories_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Psychology,
                            contentDescription = stringResource(R.string.quick_nav_memories),
                            tint = NeonCyan,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    IconButton(
                        onClick = onOpenChat,
                        modifier = Modifier.testTag("home_chat_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Chat,
                            contentDescription = stringResource(R.string.quick_nav_chat),
                            tint = TextPrimary.copy(alpha = 0.88f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Text(
                    text = if (memoryCount > 0) "$memoryCount memories" else stringResource(R.string.app_name),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("home_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.cd_settings),
                        tint = TextPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // Scrollable hub body
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(4.dp))

                SwirlingVoiceOrb(
                    action = action,
                    companion = companion,
                    size = 204.dp,
                    isThinking = isSending
                )

                Text(
                    text = companion.displayName,
                    style = MaterialTheme.typography.displaySmall,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(4.dp))

                AnimatedContent(
                    targetState = action.captionBn,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "stage_caption"
                ) { caption ->
                    Text(
                        text = caption,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = HindSiliguri,
                            fontStyle = FontStyle.Italic,
                            color = SoftMagenta.copy(alpha = 0.9f)
                        ),
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(Modifier.height(18.dp))

                // Quick mode strip: Chat / Live Voice / Memories
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickModeChip(
                        label = stringResource(R.string.quick_nav_voice),
                        icon = Icons.Rounded.GraphicEq,
                        accent = NeonCyan,
                        tag = "chip_live_voice",
                        onClick = onOpenLiveVoice,
                        modifier = Modifier.weight(1f)
                    )
                    QuickModeChip(
                        label = stringResource(R.string.quick_nav_chat),
                        icon = Icons.AutoMirrored.Rounded.Chat,
                        accent = ElectricViolet,
                        tag = "chip_chat",
                        onClick = onOpenChat,
                        modifier = Modifier.weight(1f)
                    )
                    QuickModeChip(
                        label = stringResource(R.string.quick_nav_memories),
                        icon = Icons.Rounded.AutoAwesome,
                        accent = SoftMagenta,
                        tag = "chip_memories",
                        onClick = onOpenMemories,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(16.dp))

                // Starter prompt glass cards
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    starters.forEachIndexed { idx, starter ->
                        val titleText = stringResource(starter.titleRes)
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("starter_card_$idx"),
                            cornerRadius = 20.dp,
                            onClick = {
                                onSendPrompt(titleText)
                                onOpenChat()
                            }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                GlowIconBadge(
                                    icon = starter.icon,
                                    contentDescription = null,
                                    accentStart = starter.startColor,
                                    accentEnd = starter.endColor,
                                    size = 42.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = titleText,
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = HindSiliguri)
                                    )
                                    Text(
                                        text = stringResource(starter.subRes),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = HindSiliguri)
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = TextSecondary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
            }

            // Bottom pill input bar with quick + menu
            Box {
                DropdownMenu(
                    expanded = showPlusMenu,
                    onDismissRequest = { showPlusMenu = false },
                    containerColor = DeepNavy,
                    shape = RoundedCornerShape(18.dp)
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.quick_nav_voice), color = TextPrimary) },
                        leadingIcon = { Icon(Icons.Rounded.GraphicEq, null, tint = NeonCyan) },
                        onClick = {
                            showPlusMenu = false
                            onOpenLiveVoice()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.quick_nav_memories), color = TextPrimary) },
                        leadingIcon = { Icon(Icons.Rounded.Psychology, null, tint = SoftMagenta) },
                        onClick = {
                            showPlusMenu = false
                            onOpenMemories()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.quick_nav_chat), color = TextPrimary) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Chat, null, tint = ElectricViolet) },
                        onClick = {
                            showPlusMenu = false
                            onOpenChat()
                        }
                    )
                }

                BottomPillInputBar(
                    text = draftText,
                    onTextChange = { draftText = it },
                    onSendClick = {
                        val toSend = draftText.trim()
                        if (toSend.isNotEmpty()) {
                            draftText = ""
                            onSendPrompt(toSend)
                            onOpenChat()
                        }
                    },
                    onMicClick = onOpenLiveVoice,
                    onPlusClick = { showPlusMenu = true },
                    enabled = !isSending
                )
            }
        }
    }
}

@Composable
private fun QuickModeChip(
    label: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier.testTag(tag),
        cornerRadius = 18.dp,
        borderColor = accent.copy(alpha = 0.28f),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextPrimary,
                maxLines = 1
            )
        }
    }
}
