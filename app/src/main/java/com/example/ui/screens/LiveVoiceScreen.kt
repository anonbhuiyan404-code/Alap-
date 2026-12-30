package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.model.CompanionAction
import com.example.data.model.CompanionType
import com.example.data.model.LiveVoiceState
import com.example.ui.components.AudioEqualizerBars
import com.example.ui.components.CompanionTopBar
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonWaveBackdrop
import com.example.ui.components.WaveVoiceSphere
import com.example.ui.theme.CoralRed
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.GlassBorderStrong
import com.example.ui.theme.GlassFillStrong
import com.example.ui.theme.HindSiliguri
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SoftMagenta
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun LiveVoiceScreen(
    companion: CompanionType,
    action: CompanionAction,
    voiceState: LiveVoiceState,
    amplitude: Float,
    liveCaptionBn: String,
    partialTranscript: String,
    isMuted: Boolean,
    isRecognitionAvailable: Boolean,
    onBack: () -> Unit,
    onStartListening: () -> Unit,
    onToggleMute: () -> Unit,
    onEndCall: () -> Unit,
    onSwitchCompanion: (CompanionType) -> Unit
) {
    val context = LocalContext.current
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var showOverflow by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted) onStartListening()
    }

    BackHandler {
        onEndCall()
        onBack()
    }

    DisposableEffect(Unit) {
        onDispose { onEndCall() }
    }

    val statusText = when (voiceState) {
        LiveVoiceState.LISTENING -> stringResource(R.string.voice_status_listening)
        LiveVoiceState.THINKING -> stringResource(R.string.voice_status_thinking)
        LiveVoiceState.SPEAKING -> stringResource(R.string.voice_status_speaking)
        LiveVoiceState.MUTED -> stringResource(R.string.voice_status_muted)
        LiveVoiceState.IDLE -> stringResource(R.string.voice_status_idle)
    }

    NeonWaveBackdrop(glowColor = ElectricViolet, glowSecondary = SoftMagenta) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CompanionTopBar(
                title = stringResource(R.string.live_voice_title),
                subtitle = "${companion.displayName} • bn-BD",
                onBackClick = {
                    onEndCall()
                    onBack()
                },
                actions = {
                    Box {
                        IconButton(
                            onClick = { showOverflow = true },
                            modifier = Modifier.testTag("live_voice_more_button")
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
                        }
                    }
                }
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                WaveVoiceSphere(
                    voiceState = voiceState,
                    amplitude = amplitude,
                    size = 264.dp
                )

                Spacer(Modifier.height(14.dp))

                Text(
                    text = statusText,
                    style = MaterialTheme.typography.headlineMedium,
                    color = when (voiceState) {
                        LiveVoiceState.LISTENING -> NeonCyan
                        LiveVoiceState.SPEAKING -> SoftMagenta
                        LiveVoiceState.THINKING -> TextPrimary
                        LiveVoiceState.MUTED -> TextSecondary
                        LiveVoiceState.IDLE -> TextPrimary
                    }
                )

                Spacer(Modifier.height(12.dp))

                AudioEqualizerBars(
                    voiceState = voiceState,
                    amplitude = amplitude
                )

                Spacer(Modifier.height(20.dp))

                val captionToShow = when {
                    voiceState == LiveVoiceState.LISTENING && partialTranscript.isNotBlank() -> partialTranscript
                    liveCaptionBn.isNotBlank() -> liveCaptionBn
                    else -> action.captionBn
                }

                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 20.dp
                ) {
                    Text(
                        text = captionToShow,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = HindSiliguri,
                            fontStyle = if (liveCaptionBn.isBlank() && partialTranscript.isBlank()) {
                                FontStyle.Italic
                            } else {
                                FontStyle.Normal
                            }
                        ),
                        color = TextPrimary.copy(alpha = 0.92f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp)
                    )
                }

                if (!hasMicPermission) {
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                        modifier = Modifier.testTag("grant_mic_permission_button")
                    ) {
                        Text(stringResource(R.string.voice_permission_button))
                    }
                } else if (!isRecognitionAvailable) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.voice_not_available),
                        style = MaterialTheme.typography.labelMedium,
                        color = CoralRed,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Bottom 3 circular controls: Mic (purple glow), Mute/Pause, End Call (coral red #EF4444)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .padding(bottom = 32.dp, top = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left: Purple-glowing Microphone button
                Box(
                    modifier = Modifier
                        .size(66.dp)
                        .shadow(16.dp, CircleShape, ambientColor = ElectricViolet, spotColor = SoftMagenta)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = if (voiceState == LiveVoiceState.LISTENING) {
                                    listOf(NeonCyan, ElectricViolet, SoftMagenta)
                                } else {
                                    listOf(ElectricViolet, SoftMagenta)
                                }
                            )
                        )
                        .border(BorderStroke(1.5.dp, Color.White.copy(alpha = 0.28f)), CircleShape)
                        .clickable {
                            if (hasMicPermission) {
                                onStartListening()
                            } else {
                                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                        .testTag("live_mic_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (voiceState == LiveVoiceState.LISTENING) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = stringResource(R.string.cd_mic),
                        tint = TextPrimary,
                        modifier = Modifier.size(30.dp)
                    )
                }

                // Center: Mute / Pause audio toggle
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(GlassFillStrong)
                        .border(1.dp, GlassBorderStrong, CircleShape)
                        .clickable(onClick = onToggleMute)
                        .testTag("live_mute_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = stringResource(R.string.cd_mute),
                        tint = if (isMuted) SoftMagenta else TextPrimary,
                        modifier = Modifier.size(26.dp)
                    )
                }

                // Right: Coral-red End Call button
                Box(
                    modifier = Modifier
                        .size(66.dp)
                        .shadow(14.dp, CircleShape, ambientColor = CoralRed, spotColor = CoralRed)
                        .clip(CircleShape)
                        .background(CoralRed)
                        .clickable {
                            onEndCall()
                            onBack()
                        }
                        .testTag("live_end_call_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CallEnd,
                        contentDescription = stringResource(R.string.cd_end_call),
                        tint = TextPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }
}
