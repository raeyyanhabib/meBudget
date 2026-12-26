package com.mebudget.app.domain.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

class OnDeviceVoiceManager(
    private val context: Context,
    private val onPartialResult: (String) -> Unit,
    private val onFinalResult: (String) -> Unit,
    private val onError: (Int) -> Unit
) {
    private var recognizer: SpeechRecognizer? = null
    private val handler = Handler(Looper.getMainLooper())
    private var latestTranscript = ""

    private val silenceRunnable = Runnable {
        stopAndFinalize()
    }

    fun startListening(languageTag: String) {
        if (!SpeechRecognizer.isOnDeviceRecognitionAvailable(context)) {
            onError(SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED)
            return
        }
        latestTranscript = ""
        recognizer = SpeechRecognizer.createOnDeviceSpeechRecognizer(context).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) = resetSilenceTimer()
                override fun onBeginningOfSpeech() = resetSilenceTimer()
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onEvent(eventType: Int, params: Bundle?) {}

                override fun onPartialResults(partialResults: Bundle?) {
                    val text = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull().orEmpty()
                    if (text.isNotBlank()) {
                        latestTranscript = text
                        onPartialResult(text)
                        resetSilenceTimer()
                    }
                }

                override fun onResults(results: Bundle?) {
                    handler.removeCallbacks(silenceRunnable)
                    val finalText = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull() ?: latestTranscript
                    onFinalResult(finalText)
                }

                override fun onError(error: Int) {
                    handler.removeCallbacks(silenceRunnable)
                    if (latestTranscript.isNotBlank()) onFinalResult(latestTranscript)
                    else onError(error)
                }
            })
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
        }
        recognizer?.startListening(intent)
    }

    /** Called by the manual OK/Send button or after 3 seconds of silence */
    fun stopAndFinalize() {
        handler.removeCallbacks(silenceRunnable)
        recognizer?.stopListening()
    }

    private fun resetSilenceTimer() {
        handler.removeCallbacks(silenceRunnable)
        handler.postDelayed(silenceRunnable, SILENCE_TIMEOUT_MS)
    }

    fun destroy() {
        handler.removeCallbacks(silenceRunnable)
        recognizer?.destroy()
        recognizer = null
    }

    private companion object {
        const val SILENCE_TIMEOUT_MS = 3000L // 3-second auto-transcribe
    }
}
