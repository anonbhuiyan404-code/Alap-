package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.data.model.CompanionType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

private const val TAG = "VoiceEngine"
private val BANGLA_BD = Locale.Builder().setLanguage("bn").setRegion("BD").build()

class VoiceEngine(context: Context) {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var isTtsReady = false
    private var isMuted = false
    private var listenSessionToken = 0
    private var activeUtteranceId: String? = null

    private val _amplitude = MutableStateFlow(0f)
    val amplitude: StateFlow<Float> = _amplitude.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private var onSpeakingDoneCallback: (() -> Unit)? = null

    init {
        initTts()
    }

    private fun initTts() {
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val engine = tts ?: return@TextToSpeech
                val bdResult = engine.setLanguage(BANGLA_BD)
                if (bdResult == TextToSpeech.LANG_MISSING_DATA || bdResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                    val bnResult = engine.setLanguage(Locale.Builder().setLanguage("bn").build())
                    if (bnResult == TextToSpeech.LANG_MISSING_DATA || bnResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                        Log.w(TAG, "Bangla TTS locale not installed on device; using system default.")
                    }
                }
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        if (utteranceId != null && utteranceId == activeUtteranceId) {
                            _isSpeaking.value = true
                            _amplitude.value = 0.62f
                        }
                    }

                    override fun onDone(utteranceId: String?) {
                        if (utteranceId == null || utteranceId == activeUtteranceId) {
                            activeUtteranceId = null
                            _isSpeaking.value = false
                            _amplitude.value = 0f
                            val cb = onSpeakingDoneCallback
                            onSpeakingDoneCallback = null
                            mainHandler.post { cb?.invoke() }
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        if (utteranceId == null || utteranceId == activeUtteranceId) {
                            activeUtteranceId = null
                            _isSpeaking.value = false
                            _amplitude.value = 0f
                            val cb = onSpeakingDoneCallback
                            onSpeakingDoneCallback = null
                            mainHandler.post { cb?.invoke() }
                        }
                    }
                })
                isTtsReady = true
            } else {
                Log.w(TAG, "TextToSpeech initialization failed with status=$status")
            }
        }
    }

    fun isRecognitionAvailable(): Boolean =
        SpeechRecognizer.isRecognitionAvailable(appContext)

    fun setMuted(muted: Boolean) {
        isMuted = muted
        if (muted) {
            stopSpeaking()
        }
    }

    fun startListening(
        onFinalResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        mainHandler.post {
            if (!isRecognitionAvailable()) {
                onError("Voice recognition is unavailable on this device.")
                return@post
            }
            stopSpeaking()
            stopListeningInternal()
            val token = ++listenSessionToken
            _partialTranscript.value = ""

            val recognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
            speechRecognizer = recognizer
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    if (token != listenSessionToken) return
                    _isListening.value = true
                    _amplitude.value = 0.25f
                }

                override fun onBeginningOfSpeech() {
                    if (token != listenSessionToken) return
                    _isListening.value = true
                }

                override fun onRmsChanged(rmsdB: Float) {
                    if (token != listenSessionToken) return
                    val normalized = ((rmsdB + 2f) / 12f).coerceIn(0.08f, 1f)
                    _amplitude.value = normalized
                }

                override fun onBufferReceived(buffer: ByteArray?) = Unit

                override fun onEndOfSpeech() {
                    if (token != listenSessionToken) return
                    _isListening.value = false
                    _amplitude.value = 0.1f
                }

                override fun onError(error: Int) {
                    if (token != listenSessionToken) return
                    _isListening.value = false
                    _amplitude.value = 0f
                    if (error == SpeechRecognizer.ERROR_CLIENT) {
                        return
                    }
                    val message = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH -> "No speech heard. Tap mic to try again."
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Listening timed out. Tap mic again."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required."
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                            "Network issue during speech recognition."
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Microphone is busy. Please wait a moment."
                        else -> "Could not hear clearly. Please try again."
                    }
                    onError(message)
                }

                override fun onResults(results: Bundle?) {
                    if (token != listenSessionToken) return
                    _isListening.value = false
                    _amplitude.value = 0f
                    val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    _partialTranscript.value = text
                    if (text.isNotEmpty()) {
                        onFinalResult(text)
                    } else {
                        onError("No speech detected. Tap mic to speak.")
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    if (token != listenSessionToken) return
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    if (partial.isNotEmpty()) {
                        _partialTranscript.value = partial
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "bn-BD")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, appContext.packageName)
            }
            try {
                recognizer.startListening(intent)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start SpeechRecognizer", e)
                if (token == listenSessionToken) {
                    _isListening.value = false
                    onError("Unable to start microphone right now.")
                }
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            stopListeningInternal()
        }
    }

    private fun stopListeningInternal() {
        listenSessionToken++
        try {
            speechRecognizer?.stopListening()
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        } finally {
            speechRecognizer = null
            _isListening.value = false
            if (!_isSpeaking.value) _amplitude.value = 0f
        }
    }

    fun speak(
        ttsText: String,
        companion: CompanionType,
        onComplete: () -> Unit = {}
    ) {
        if (isMuted) {
            onComplete()
            return
        }
        val cleaned = formatExpressiveTextForTts(ttsText)
        if (cleaned.isBlank() || !isTtsReady) {
            onComplete()
            return
        }
        mainHandler.post {
            val engine = tts ?: run {
                onComplete()
                return@post
            }
            val utteranceId = UUID.randomUUID().toString()
            activeUtteranceId = utteranceId
            onSpeakingDoneCallback = onComplete
            engine.setPitch(companion.ttsPitch)
            engine.setSpeechRate(companion.ttsRate)
            val result = engine.speak(cleaned, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
            if (result == TextToSpeech.ERROR) {
                activeUtteranceId = null
                _isSpeaking.value = false
                _amplitude.value = 0f
                val cb = onSpeakingDoneCallback
                onSpeakingDoneCallback = null
                cb?.invoke()
            }
        }
    }

    fun stopSpeaking() {
        mainHandler.post {
            activeUtteranceId = null
            onSpeakingDoneCallback = null
            try {
                tts?.stop()
            } catch (_: Exception) {
            }
            _isSpeaking.value = false
            if (!_isListening.value) _amplitude.value = 0f
        }
    }

    fun release() {
        stopListening()
        stopSpeaking()
        mainHandler.post {
            try {
                tts?.shutdown()
            } catch (_: Exception) {
            }
            tts = null
            isTtsReady = false
        }
    }

    /**
     * Converts light expressive tags (<chuckle>, <sigh>, <short pause>) into natural prosodic pauses
     * for on-device bn-BD TTS playback while preserving natural Bangla text.
     */
    private fun formatExpressiveTextForTts(raw: String): String = raw
        .replace(Regex("<short pause>", RegexOption.IGNORE_CASE), "... ")
        .replace(Regex("<chuckle>", RegexOption.IGNORE_CASE), "হিহি, ")
        .replace(Regex("<sigh>", RegexOption.IGNORE_CASE), "হুম... ")
        .replace(Regex("<[^>]+>"), "")
        .replace(Regex("\\s+"), " ")
        .trim()
}
