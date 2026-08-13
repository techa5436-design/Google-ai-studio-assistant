package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import com.example.data.models.SpeechState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

class VoiceManager(
    private val context: Context,
    private val onRecognizedText: (String) -> Unit
) : TextToSpeech.OnInitListener {

    private var speechRecognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = null
    private var isTtsReady = false

    private val _speechState = MutableStateFlow(SpeechState.IDLE)
    val speechState: StateFlow<SpeechState> = _speechState.asStateFlow()

    private val _partialSpeechText = MutableStateFlow("")
    val partialSpeechText: StateFlow<String> = _partialSpeechText.asStateFlow()

    private val _isAudioPermissionGranted = MutableStateFlow(false)
    val isAudioPermissionGranted: StateFlow<Boolean> = _isAudioPermissionGranted.asStateFlow()

    init {
        initTts()
        initRecognizer()
    }

    private fun initTts() {
        textToSpeech = TextToSpeech(context, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            textToSpeech?.language = Locale.US
            textToSpeech?.setSpeechRate(1.0f)
            textToSpeech?.setPitch(1.05f)
            isTtsReady = true
        }
    }

    fun updatePermissionState(granted: Boolean) {
        _isAudioPermissionGranted.value = granted
        if (granted && speechRecognizer == null) {
            initRecognizer()
        }
    }

    private fun initRecognizer() {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _speechState.value = SpeechState.LISTENING
                        _partialSpeechText.value = ""
                    }

                    override fun onBeginningOfSpeech() {
                        _speechState.value = SpeechState.LISTENING
                    }

                    override fun onRmsChanged(rmsdB: Float) {
                        // Can drive sound wave visualizer amplitude if desired
                    }

                    override fun onBufferReceived(buffer: ByteArray?) {}

                    override fun onEndOfSpeech() {
                        _speechState.value = SpeechState.PROCESSING
                    }

                    override fun onError(error: Int) {
                        _speechState.value = SpeechState.IDLE
                    }

                    override fun onResults(results: Bundle?) {
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val text = matches?.firstOrNull() ?: ""
                        _partialSpeechText.value = text
                        _speechState.value = SpeechState.PROCESSING
                        if (text.isNotBlank()) {
                            onRecognizedText(text)
                        } else {
                            _speechState.value = SpeechState.IDLE
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val text = matches?.firstOrNull() ?: ""
                        if (text.isNotBlank()) {
                            _partialSpeechText.value = text
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }
        }
    }

    fun startListening() {
        if (speechRecognizer == null) {
            initRecognizer()
        }

        stopSpeaking()

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }

        try {
            _speechState.value = SpeechState.LISTENING
            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            _speechState.value = SpeechState.IDLE
        }
    }

    fun stopListening() {
        speechRecognizer?.stopListening()
        if (_speechState.value == SpeechState.LISTENING) {
            _speechState.value = SpeechState.IDLE
        }
    }

    fun speakText(text: String, onComplete: (() -> Unit)? = null) {
        if (!isTtsReady || text.isBlank()) {
            onComplete?.invoke()
            return
        }

        stopListening()
        _speechState.value = SpeechState.SPEAKING

        val params = Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "AURA_UTTERANCE_${System.currentTimeMillis()}")
        }

        textToSpeech?.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                _speechState.value = SpeechState.SPEAKING
            }

            override fun onDone(utteranceId: String?) {
                _speechState.value = SpeechState.IDLE
                onComplete?.invoke()
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                _speechState.value = SpeechState.IDLE
            }
        })

        // Clean text formatting for natural TTS reading (no markdown)
        val cleanSpeechText = text.replace("*", "").replace("#", "").replace("- ", "").trim()
        textToSpeech?.speak(cleanSpeechText, TextToSpeech.QUEUE_FLUSH, params, "AURA_UTTERANCE")
    }

    fun stopSpeaking() {
        if (textToSpeech?.isSpeaking == true) {
            textToSpeech?.stop()
        }
        if (_speechState.value == SpeechState.SPEAKING) {
            _speechState.value = SpeechState.IDLE
        }
    }

    fun setSpeechState(state: SpeechState) {
        _speechState.value = state
    }

    fun destroy() {
        try {
            speechRecognizer?.destroy()
            textToSpeech?.stop()
            textToSpeech?.shutdown()
        } catch (e: Exception) {
            // Cleanup safety
        }
    }
}
