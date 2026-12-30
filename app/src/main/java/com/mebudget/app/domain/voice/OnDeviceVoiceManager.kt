package com.mebudget.app.domain.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.mebudget.app.util.AppLogger

/**
 * Hardened wrapper around Android 12+ on-device [SpeechRecognizer].
 * - Uses applicationContext to avoid leaking the Activity to system binder calls.
 * - Filters stale callbacks with a session ID.
 * - Short-circuits silent sessions cleanly without calling stopListening().
 * - Defers cancel()/destroy() onto the main Handler so it never runs re-entrantly
 *   inside a RecognitionListener callback (which causes crashes/ANRs on Android 12-15+).
 */
class OnDeviceVoiceManager(
    context: Context,
    private val onPartialResult: (String) -> Unit,
    private val onFinalResult: (String) -> Unit,
    private val onNoSpeech: () -> Unit,
    private val onError: (Int) -> Unit
) {
    private val appContext = context.applicationContext
    private var recognizer: SpeechRecognizer? = null
    private val handler = Handler(Looper.getMainLooper())

    private var sessionId = 0
    private var activeSessionId = -1
    private var speechDetected = false
    private var latestTranscript = ""

    private val silenceRunnable = Runnable {
        AppLogger.action("voice_silence_timeout", "Auto-finalizing after ${SILENCE_TIMEOUT_MS}ms")
        stopAndFinalize()
    }

    private val finalizeFallbackRunnable = Runnable {
        if (activeSessionId == -1) return@Runnable
        val fallback = latestTranscript.trim()
        AppLogger.warn("Voice finalize fallback triggered; chars=${fallback.length}")
        releaseRecognizerDeferred()
        if (fallback.isNotBlank()) {
            onFinalResult(fallback)
        } else {
            onNoSpeech()
        }
    }

    fun startListening(languageTag: String) {
        releaseRecognizerDeferred()

        val available = runCatching {
            SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext)
        }.getOrDefault(false)
        if (!available) {
            AppLogger.warn("On-device speech recognition unavailable for language=$languageTag")
            onError(SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED)
            return
        }

        val currentSessionId = ++sessionId
        activeSessionId = currentSessionId
        speechDetected = false
        latestTranscript = ""
        AppLogger.action("voice_start", "session=$currentSessionId language=$languageTag")

        val instance = runCatching {
            SpeechRecognizer.createOnDeviceSpeechRecognizer(appContext)
        }.onFailure { err ->
            AppLogger.error("Failed to create on-device SpeechRecognizer", err)
        }.getOrNull()

        if (instance == null) {
            activeSessionId = -1
            onError(SpeechRecognizer.ERROR_CLIENT)
            return
        }

        instance.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                if (currentSessionId != activeSessionId) return
                resetSilenceTimer()
            }

            override fun onBeginningOfSpeech() {
                if (currentSessionId != activeSessionId) return
                speechDetected = true
                resetSilenceTimer()
            }

            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onEvent(eventType: Int, params: Bundle?) {}

            override fun onPartialResults(partialResults: Bundle?) {
                if (currentSessionId != activeSessionId) return
                val hypotheses = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    .orEmpty()
                val text = VoiceTranscriptSanitizer.sanitize(hypotheses)
                if (text.isNotBlank()) {
                    speechDetected = true
                    latestTranscript = text
                    onPartialResult(text)
                    resetSilenceTimer()
                }
            }

            override fun onResults(results: Bundle?) {
                if (currentSessionId != activeSessionId) return
                val hypotheses = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    .orEmpty()
                val finalText = VoiceTranscriptSanitizer.sanitize(hypotheses)
                    .ifBlank { latestTranscript }
                    .trim()
                AppLogger.action("voice_result", "session=$currentSessionId chars=${finalText.length}")
                releaseRecognizerDeferred()
                if (finalText.isNotBlank()) {
                    onFinalResult(finalText)
                } else {
                    onNoSpeech()
                }
            }

            override fun onError(error: Int) {
                if (currentSessionId != activeSessionId) return
                val fallback = latestTranscript.trim()
                releaseRecognizerDeferred()
                when {
                    fallback.isNotBlank() -> {
                        AppLogger.warn("Voice error=$error; keeping partial chars=${fallback.length}")
                        onFinalResult(fallback)
                    }
                    error == SpeechRecognizer.ERROR_NO_MATCH ||
                        error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT ||
                        error == SpeechRecognizer.ERROR_AUDIO -> {
                        AppLogger.action("voice_no_speech_error", "error=$error")
                        onNoSpeech()
                    }
                    else -> {
                        AppLogger.warn("Voice error=$error with empty transcript")
                        onError(error)
                    }
                }
            }
        })

        recognizer = instance

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
        }

        val started = runCatching {
            instance.startListening(intent)
        }.onFailure { err ->
            AppLogger.error("SpeechRecognizer.startListening failed", err)
        }.isSuccess

        if (!started) {
            releaseRecognizerDeferred()
            onError(SpeechRecognizer.ERROR_CLIENT)
            return
        }

        // Start silence guard immediately so stalling during service bind never hangs the UI.
        resetSilenceTimer()
    }

    /** Called by the manual OK/Confirm button or after 3 seconds of silence. */
    fun stopAndFinalize() {
        handler.removeCallbacks(silenceRunnable)
        if (activeSessionId == -1) return

        // Avoid calling stopListening() when nothing was spoken (can crash/ANR on some builds).
        if (!speechDetected && latestTranscript.isBlank()) {
            AppLogger.action("voice_stop_silent")
            releaseRecognizerDeferred()
            onNoSpeech()
            return
        }

        AppLogger.action("voice_stop_finalize")
        val stopResult = runCatching {
            recognizer?.stopListening()
        }.onFailure { err ->
            AppLogger.error("SpeechRecognizer.stopListening failed", err)
        }

        if (stopResult.isFailure) {
            val fallback = latestTranscript.trim()
            releaseRecognizerDeferred()
            if (fallback.isNotBlank()) onFinalResult(fallback) else onNoSpeech()
            return
        }

        handler.removeCallbacks(finalizeFallbackRunnable)
        handler.postDelayed(finalizeFallbackRunnable, FINALIZE_FALLBACK_MS)
    }

    private fun resetSilenceTimer() {
        handler.removeCallbacks(silenceRunnable)
        handler.postDelayed(silenceRunnable, SILENCE_TIMEOUT_MS)
    }

    private fun releaseRecognizerDeferred() {
        handler.removeCallbacks(silenceRunnable)
        handler.removeCallbacks(finalizeFallbackRunnable)
        activeSessionId = -1
        val target = recognizer ?: return
        recognizer = null
        handler.post {
            runCatching { target.cancel() }
            runCatching { target.destroy() }
        }
    }

    fun cancel() {
        releaseRecognizerDeferred()
    }

    fun destroy() {
        releaseRecognizerDeferred()
    }

    private companion object {
        const val SILENCE_TIMEOUT_MS = 3000L
        const val FINALIZE_FALLBACK_MS = 1500L
    }
}
