package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

enum class VoiceCommandAction {
    START,
    PAUSE,
    RESUME,
    RESTART,
    FASTER,
    SLOWER
}

data class VoiceControlState(
    val isListening: Boolean = false,
    val isSpeechDetected: Boolean = false,
    val rmsLevel: Float = 0f,
    val lastHeardText: String = "",
    val statusNote: String = "Voice control off",
    val isAvailable: Boolean = true
)

class VoiceControlManager(
    private val context: Context,
    private val onCommand: (VoiceCommandAction) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var shouldKeepListening = false

    private var startWord = "start"
    private var pauseWord = "pause"
    private var resumeWord = "resume"
    private var lastCommandTimestamp = 0L

    private val _state = MutableStateFlow(
        VoiceControlState(
            isAvailable = SpeechRecognizer.isRecognitionAvailable(context)
        )
    )
    val state: StateFlow<VoiceControlState> = _state.asStateFlow()

    fun updateKeywords(start: String, pause: String, resume: String) {
        startWord = start.trim().lowercase(Locale.US).ifEmpty { "start" }
        pauseWord = pause.trim().lowercase(Locale.US).ifEmpty { "pause" }
        resumeWord = resume.trim().lowercase(Locale.US).ifEmpty { "resume" }
    }

    fun startListening() {
        mainHandler.post {
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                _state.value = _state.value.copy(
                    isListening = false,
                    isAvailable = false,
                    statusNote = "Speech recognition unavailable on this device"
                )
                return@post
            }
            shouldKeepListening = true
            ensureRecognizerAndListen()
        }
    }

    fun stopListening() {
        mainHandler.post {
            shouldKeepListening = false
            mainHandler.removeCallbacksAndMessages(null)
            runCatching {
                recognizer?.stopListening()
                recognizer?.cancel()
                recognizer?.destroy()
            }
            recognizer = null
            _state.value = _state.value.copy(
                isListening = false,
                isSpeechDetected = false,
                rmsLevel = 0f,
                statusNote = "Voice control paused"
            )
        }
    }

    fun release() {
        stopListening()
    }

    private fun ensureRecognizerAndListen() {
        if (!shouldKeepListening) return
        runCatching {
            recognizer?.destroy()
            val sr = SpeechRecognizer.createSpeechRecognizer(context.applicationContext)
            recognizer = sr
            sr.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _state.value = _state.value.copy(
                        isListening = true,
                        statusNote = "Listening for voice & commands…"
                    )
                }

                override fun onBeginningOfSpeech() {
                    _state.value = _state.value.copy(isSpeechDetected = true)
                }

                override fun onRmsChanged(rmsdB: Float) {
                    val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                    _state.value = _state.value.copy(
                        rmsLevel = normalized,
                        isSpeechDetected = rmsdB > 2.2f
                    )
                }

                override fun onBufferReceived(buffer: ByteArray?) = Unit

                override fun onEndOfSpeech() {
                    _state.value = _state.value.copy(isSpeechDetected = false, rmsLevel = 0f)
                }

                override fun onError(error: Int) {
                    _state.value = _state.value.copy(
                        isSpeechDetected = false,
                        rmsLevel = 0f,
                        statusNote = when (error) {
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission needed"
                            SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Listening…"
                            else -> "Reconnecting microphone…"
                        }
                    )
                    if (shouldKeepListening && error != SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                        scheduleRestart(350L)
                    }
                }

                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                    handleTranscript(matches.firstOrNull().orEmpty())
                    if (shouldKeepListening) {
                        scheduleRestart(180L)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull().orEmpty()
                    if (partial.isNotBlank()) {
                        handleTranscript(partial)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }
            sr.startListening(intent)
        }.onFailure {
            _state.value = _state.value.copy(
                isListening = false,
                statusNote = "Could not start speech recognition"
            )
        }
    }

    private fun scheduleRestart(delayMs: Long) {
        mainHandler.removeCallbacksAndMessages(null)
        mainHandler.postDelayed({
            if (shouldKeepListening) {
                ensureRecognizerAndListen()
            }
        }, delayMs)
    }

    private fun handleTranscript(raw: String) {
        val cleaned = raw.trim()
        if (cleaned.isEmpty()) return
        val lower = cleaned.lowercase(Locale.US)
        _state.value = _state.value.copy(lastHeardText = cleaned)

        val now = System.currentTimeMillis()
        if (now - lastCommandTimestamp < 900L) return

        val tokens = lower.split(Regex("\\s+"))
        val tail = tokens.takeLast(3)

        val action = when {
            tail.any { it == pauseWord || it == "pause" || it == "stop" || it == "hold" } -> VoiceCommandAction.PAUSE
            tail.any { it == resumeWord || it == "resume" || it == "continue" } -> VoiceCommandAction.RESUME
            tail.any { it == startWord || it == "start" || it == "play" } -> VoiceCommandAction.START
            tail.any { it == "restart" || it == "top" } -> VoiceCommandAction.RESTART
            tail.any { it == "faster" } -> VoiceCommandAction.FASTER
            tail.any { it == "slower" } -> VoiceCommandAction.SLOWER
            else -> null
        }

        if (action != null) {
            lastCommandTimestamp = now
            onCommand(action)
        }
    }
}
