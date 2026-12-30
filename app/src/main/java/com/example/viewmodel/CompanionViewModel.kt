package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.GeminiCompanionService
import com.example.data.model.ChatMessage
import com.example.data.model.CompanionAction
import com.example.data.model.CompanionType
import com.example.data.model.LiveVoiceState
import com.example.data.model.MemoryCategory
import com.example.data.model.MemoryItem
import com.example.data.model.UiState
import com.example.data.model.UserGender
import com.example.data.model.UserProfile
import com.example.data.repository.CompanionRepository
import com.example.voice.VoiceEngine
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "CompanionViewModel"

class CompanionViewModel(
    private val uid: String,
    private val displayName: String?,
    private val repository: CompanionRepository,
    private val aiService: GeminiCompanionService,
    val voiceEngine: VoiceEngine
) : ViewModel() {

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeProfile(uid)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(UiState.Error(rootError.message ?: "Failed to load profile"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val memoriesState: StateFlow<UiState<List<MemoryItem>>> = repository.observeMemories(uid)
        .map<List<MemoryItem>, UiState<List<MemoryItem>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(UiState.Error(rootError.message ?: "Failed to load memories"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val messagesState: StateFlow<UiState<List<ChatMessage>>> = repository.observeMessages(uid)
        .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(UiState.Error(rootError.message ?: "Failed to load messages"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    private val _currentAction = MutableStateFlow(CompanionAction.SMILE)
    val currentAction: StateFlow<CompanionAction> = _currentAction.asStateFlow()

    private val _lastStyleNote = MutableStateFlow("casual-tumi")
    val lastStyleNote: StateFlow<String> = _lastStyleNote.asStateFlow()

    private val _isSending = MutableStateFlow(false)
    val isSending: StateFlow<Boolean> = _isSending.asStateFlow()

    private val _liveVoiceState = MutableStateFlow(LiveVoiceState.IDLE)
    val liveVoiceState: StateFlow<LiveVoiceState> = _liveVoiceState.asStateFlow()

    private val _liveCaptionBn = MutableStateFlow("")
    val liveCaptionBn: StateFlow<String> = _liveCaptionBn.asStateFlow()

    private val _isAudioMuted = MutableStateFlow(false)
    val isAudioMuted: StateFlow<Boolean> = _isAudioMuted.asStateFlow()

    private val _noticeMessage = MutableStateFlow<String?>(null)
    val noticeMessage: StateFlow<String?> = _noticeMessage.asStateFlow()

    init {
        retryProfileInit()
    }

    fun retryProfileInit() {
        viewModelScope.launch {
            repository.ensureProfileExists(displayName)
                .onFailure { err ->
                    _noticeMessage.value = err.localizedMessage ?: "Unable to initialize profile."
                }
        }
    }

    fun clearNotice() {
        _noticeMessage.value = null
    }

    fun currentCompanion(): CompanionType =
        (profileState.value as? UiState.Success)?.data?.parsedCompanion ?: CompanionType.MAYA

    fun isSaveMemoryEnabled(): Boolean =
        (profileState.value as? UiState.Success)?.data?.saveMemoryEnabled ?: true

    fun selectGender(gender: UserGender) {
        viewModelScope.launch {
            repository.ensureProfileExists(displayName)
                .onFailure { err ->
                    _noticeMessage.value = err.localizedMessage ?: "Failed to prepare profile."
                    return@launch
                }
            repository.setGenderAndInitialCompanion(gender)
                .onSuccess {
                    _currentAction.value = CompanionAction.WAVE
                }
                .onFailure { err ->
                    _noticeMessage.value = err.localizedMessage ?: "Failed to save preference."
                }
        }
    }

    fun switchCompanion(companion: CompanionType) {
        viewModelScope.launch {
            repository.ensureProfileExists(displayName)
                .onFailure { err ->
                    _noticeMessage.value = err.localizedMessage ?: "Failed to prepare profile."
                    return@launch
                }
            repository.switchCompanion(companion)
                .onSuccess {
                    _currentAction.value = CompanionAction.WAVE
                }
                .onFailure { err ->
                    _noticeMessage.value = err.localizedMessage ?: "Failed to switch companion."
                }
        }
    }

    fun toggleSaveMemory(enabled: Boolean) {
        viewModelScope.launch {
            repository.ensureProfileExists(displayName)
                .onFailure { err ->
                    _noticeMessage.value = err.localizedMessage ?: "Failed to prepare profile."
                    return@launch
                }
            repository.setSaveMemoryEnabled(enabled)
                .onFailure { err ->
                    _noticeMessage.value = err.localizedMessage ?: "Failed to update memory setting."
                }
        }
    }

    fun sendMessage(
        rawText: String,
        speakReply: Boolean = false
    ) {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty() || _isSending.value) return

        val companion = currentCompanion()
        val saveEnabled = isSaveMemoryEnabled()
        val currentMemories = (memoriesState.value as? UiState.Success)?.data.orEmpty()
        val currentHistory = (messagesState.value as? UiState.Success)?.data.orEmpty()

        viewModelScope.launch {
            _isSending.value = true
            _currentAction.value = CompanionAction.LISTEN
            if (speakReply) {
                _liveVoiceState.value = LiveVoiceState.THINKING
                _liveCaptionBn.value = trimmed
            }

            try {
                // Save user message bubble (not long-term memory)
                repository.addMessage(companion = companion, role = "user", text = trimmed)
                    .onFailure { err ->
                        Log.w(TAG, "Failed to persist user message: ${err.message}")
                    }

                val reply = aiService.sendTurn(
                    companion = companion,
                    userText = trimmed,
                    recentHistory = currentHistory,
                    memories = currentMemories,
                    saveMemoryEnabled = saveEnabled
                )

                _currentAction.value = reply.action
                _lastStyleNote.value = reply.styleNote

                repository.addMessage(
                    companion = companion,
                    role = "model",
                    text = reply.replyBn,
                    action = reply.action,
                    styleNote = reply.styleNote,
                    ttsText = reply.ttsText
                ).onFailure { err ->
                    Log.w(TAG, "Failed to persist model message: ${err.message}")
                    _noticeMessage.value = err.localizedMessage ?: "Reply could not be saved."
                }

                if (saveEnabled && reply.importantMemoryUpdates.isNotEmpty()) {
                    reply.importantMemoryUpdates.forEach { fact ->
                        repository.upsertMemory(
                            categoryRaw = fact.category,
                            keyRaw = fact.key,
                            valueRaw = fact.value,
                            sourceCompanion = companion.id
                        ).onFailure { err ->
                            Log.w(TAG, "Failed to save memory fact: ${err.message}")
                        }
                    }
                }

                if (speakReply) {
                    _liveCaptionBn.value = reply.replyBn
                    if (_isAudioMuted.value) {
                        _liveVoiceState.value = LiveVoiceState.MUTED
                    } else {
                        _liveVoiceState.value = LiveVoiceState.SPEAKING
                        voiceEngine.speak(reply.ttsText, companion) {
                            if (_liveVoiceState.value == LiveVoiceState.SPEAKING) {
                                _liveVoiceState.value = LiveVoiceState.IDLE
                            }
                        }
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Companion turn timed out", e)
                _noticeMessage.value = "Response timed out. Please try again."
                if (speakReply) _liveVoiceState.value = LiveVoiceState.IDLE
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Companion turn failed", e)
                _noticeMessage.value = e.localizedMessage ?: "Couldn't reach companion right now."
                if (speakReply) _liveVoiceState.value = LiveVoiceState.IDLE
            } finally {
                _isSending.value = false
            }
        }
    }

    fun replayVoice(message: ChatMessage) {
        if (_isAudioMuted.value) {
            _noticeMessage.value = "Audio is muted. Unmute in Live Voice or Settings."
            return
        }
        val companion = message.parsedCompanion
        voiceEngine.speak(message.ttsText.ifBlank { message.text }, companion)
    }

    fun toggleVoiceTurn() {
        if (_liveVoiceState.value == LiveVoiceState.LISTENING) {
            voiceEngine.stopListening()
            _liveVoiceState.value = if (_isAudioMuted.value) LiveVoiceState.MUTED else LiveVoiceState.IDLE
        } else if (_liveVoiceState.value != LiveVoiceState.THINKING) {
            startVoiceTurn()
        }
    }

    fun startVoiceTurn() {
        voiceEngine.stopSpeaking()
        _liveVoiceState.value = LiveVoiceState.LISTENING
        _currentAction.value = CompanionAction.LISTEN
        voiceEngine.startListening(
            onFinalResult = { spokenText ->
                sendMessage(spokenText, speakReply = true)
            },
            onError = { errMsg ->
                _liveVoiceState.value = if (_isAudioMuted.value) LiveVoiceState.MUTED else LiveVoiceState.IDLE
                _noticeMessage.value = errMsg
            }
        )
    }

    fun stopVoiceSession() {
        voiceEngine.stopListening()
        voiceEngine.stopSpeaking()
        _liveVoiceState.value = LiveVoiceState.IDLE
    }

    fun toggleMuteAudio() {
        val next = !_isAudioMuted.value
        _isAudioMuted.value = next
        voiceEngine.setMuted(next)
        if (next) {
            if (_liveVoiceState.value == LiveVoiceState.SPEAKING) {
                _liveVoiceState.value = LiveVoiceState.MUTED
            }
        } else {
            if (_liveVoiceState.value == LiveVoiceState.MUTED) {
                _liveVoiceState.value = LiveVoiceState.IDLE
            }
        }
    }

    fun addOrUpdateManualMemory(
        existingId: String?,
        category: MemoryCategory,
        key: String,
        value: String
    ) {
        viewModelScope.launch {
            val result = if (existingId.isNullOrBlank()) {
                repository.upsertMemory(category.id, key, value, "user")
            } else {
                repository.updateMemory(existingId, category, key, value)
            }
            result.onFailure { err ->
                _noticeMessage.value = err.localizedMessage ?: "Failed to save memory."
            }
        }
    }

    fun deleteMemory(memoryId: String) {
        viewModelScope.launch {
            repository.deleteMemory(memoryId)
                .onFailure { err ->
                    _noticeMessage.value = err.localizedMessage ?: "Failed to delete memory."
                }
        }
    }

    fun clearAllMemories() {
        viewModelScope.launch {
            repository.clearAllMemories()
                .onSuccess { _noticeMessage.value = "All saved memories cleared." }
                .onFailure { err ->
                    _noticeMessage.value = err.localizedMessage ?: "Failed to clear memories."
                }
        }
    }

    fun clearAllMessages() {
        viewModelScope.launch {
            repository.clearAllMessages()
                .onSuccess { _noticeMessage.value = "Chat history cleared." }
                .onFailure { err ->
                    _noticeMessage.value = err.localizedMessage ?: "Failed to clear chat history."
                }
        }
    }

    override fun onCleared() {
        super.onCleared()
        voiceEngine.release()
    }
}
