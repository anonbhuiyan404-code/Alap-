package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.configureAppCheck
import com.example.core.signOutFromGoogle
import com.example.data.ai.GeminiCompanionService
import com.example.data.model.AppScreen
import com.example.data.model.CompanionType
import com.example.data.model.UiState
import com.example.data.model.UserGender
import com.example.data.repository.CompanionRepository
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonWaveBackdrop
import com.example.ui.components.SettingsSheet
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.GenderOnboardingScreen
import com.example.ui.screens.HomeHubScreen
import com.example.ui.screens.LiveVoiceScreen
import com.example.ui.screens.MemoriesScreen
import com.example.ui.theme.AlapAiTheme
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.TextPrimary
import com.example.viewmodel.CompanionViewModel
import com.example.voice.VoiceEngine
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        // STEP 2: Enable dark edge-to-edge system bars matching midnight navy background
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        setContent {
            AlapAiTheme {
                AlapAiRoot()
            }
        }
    }
}

@Composable
private fun AlapAiRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val user = currentUser!!
        val uid = user.uid
        key(uid) {
            AuthenticatedWorkspace(
                uid = uid,
                displayName = user.displayName,
                email = user.email
            )
        }
    }
}

@Composable
private fun AuthenticatedWorkspace(
    uid: String,
    displayName: String?,
    email: String?
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val viewModel: CompanionViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                CompanionViewModel(
                    uid = uid,
                    displayName = displayName,
                    repository = CompanionRepository(appContext),
                    aiService = GeminiCompanionService(),
                    voiceEngine = VoiceEngine(appContext)
                )
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val memoriesState by viewModel.memoriesState.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val currentAction by viewModel.currentAction.collectAsStateWithLifecycle()
    val styleNote by viewModel.lastStyleNote.collectAsStateWithLifecycle()
    val isSending by viewModel.isSending.collectAsStateWithLifecycle()
    val liveVoiceState by viewModel.liveVoiceState.collectAsStateWithLifecycle()
    val liveCaptionBn by viewModel.liveCaptionBn.collectAsStateWithLifecycle()
    val isAudioMuted by viewModel.isAudioMuted.collectAsStateWithLifecycle()
    val noticeMessage by viewModel.noticeMessage.collectAsStateWithLifecycle()
    val amplitude by viewModel.voiceEngine.amplitude.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.voiceEngine.partialTranscript.collectAsStateWithLifecycle()

    var currentScreen by rememberSaveable { mutableStateOf(AppScreen.HOME) }
    var showSettings by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(noticeMessage) {
        val msg = noticeMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearNotice()
    }

    val profile = (profileState as? UiState.Success)?.data
    val memories = (memoriesState as? UiState.Success)?.data.orEmpty()
    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    val activeCompanion = profile?.parsedCompanion ?: CompanionType.MAYA
    val saveMemoryEnabled = profile?.saveMemoryEnabled ?: true

    Scaffold(
        containerColor = MidnightNavy,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = DeepNavy,
                    contentColor = TextPrimary,
                    actionColor = NeonCyan
                )
            }
        }
    ) { _ ->
        when {
            profileState is UiState.Error -> {
                val errMsg = (profileState as UiState.Error).message
                NeonWaveBackdrop {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        GlassCard(cornerRadius = 22.dp) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.profile_load_error),
                                    style = MaterialTheme.typography.titleMedium,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = errMsg,
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Center
                                )
                                Button(
                                    onClick = { viewModel.retryProfileInit() },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ElectricViolet,
                                        contentColor = TextPrimary
                                    )
                                ) {
                                    Text(stringResource(R.string.action_retry))
                                }
                            }
                        }
                    }
                }
            }

            profileState is UiState.Loading || profile == null -> {
                NeonWaveBackdrop {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = NeonCyan,
                            modifier = Modifier.size(34.dp),
                            strokeWidth = 3.dp
                        )
                    }
                }
            }

            profile.parsedGender == UserGender.UNSET -> {
                GenderOnboardingScreen(
                    onGenderSelected = { gender -> viewModel.selectGender(gender) }
                )
            }

            else -> {
                AnimatedContent(
                    targetState = currentScreen,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    modifier = Modifier.fillMaxSize(),
                    label = "screen_transition"
                ) { screen ->
                    when (screen) {
                        AppScreen.HOME -> HomeHubScreen(
                            companion = activeCompanion,
                            action = currentAction,
                            memoryCount = memories.size,
                            isSending = isSending,
                            onOpenSettings = { showSettings = true },
                            onOpenChat = { currentScreen = AppScreen.CHAT },
                            onOpenLiveVoice = { currentScreen = AppScreen.LIVE_VOICE },
                            onOpenMemories = { currentScreen = AppScreen.MEMORIES },
                            onSendPrompt = { prompt -> viewModel.sendMessage(prompt) }
                        )

                        AppScreen.LIVE_VOICE -> LiveVoiceScreen(
                            companion = activeCompanion,
                            action = currentAction,
                            voiceState = liveVoiceState,
                            amplitude = amplitude,
                            liveCaptionBn = liveCaptionBn,
                            partialTranscript = partialTranscript,
                            isMuted = isAudioMuted,
                            isRecognitionAvailable = viewModel.voiceEngine.isRecognitionAvailable(),
                            onBack = { currentScreen = AppScreen.HOME },
                            onStartListening = { viewModel.toggleVoiceTurn() },
                            onToggleMute = { viewModel.toggleMuteAudio() },
                            onEndCall = { viewModel.stopVoiceSession() },
                            onSwitchCompanion = { viewModel.switchCompanion(it) }
                        )

                        AppScreen.CHAT -> ChatScreen(
                            companion = activeCompanion,
                            styleNote = styleNote,
                            messages = messages,
                            isSending = isSending,
                            onBack = { currentScreen = AppScreen.HOME },
                            onSendMessage = { viewModel.sendMessage(it) },
                            onReplayVoice = { viewModel.replayVoice(it) },
                            onOpenLiveVoice = { currentScreen = AppScreen.LIVE_VOICE },
                            onOpenMemories = { currentScreen = AppScreen.MEMORIES },
                            onSwitchCompanion = { viewModel.switchCompanion(it) },
                            onClearChat = { viewModel.clearAllMessages() }
                        )

                        AppScreen.MEMORIES -> MemoriesScreen(
                            memories = memories,
                            voiceEngine = viewModel.voiceEngine,
                            onBack = { currentScreen = AppScreen.HOME },
                            onSaveMemory = { id, cat, key, value ->
                                viewModel.addOrUpdateManualMemory(id, cat, key, value)
                            },
                            onDeleteMemory = { viewModel.deleteMemory(it) },
                            onClearAll = { viewModel.clearAllMemories() }
                        )
                    }
                }
            }
        }
    }

    if (showSettings) {
        SettingsSheet(
            activeCompanion = activeCompanion,
            saveMemoryEnabled = saveMemoryEnabled,
            userEmail = email,
            onSwitchCompanion = { viewModel.switchCompanion(it) },
            onToggleSaveMemory = { viewModel.toggleSaveMemory(it) },
            onClearAllMemories = { viewModel.clearAllMemories() },
            onClearChatHistory = { viewModel.clearAllMessages() },
            onSignOut = {
                viewModel.stopVoiceSession()
                signOutFromGoogle(credentialManager, scope)
            },
            onDismiss = { showSettings = false }
        )
    }
}
