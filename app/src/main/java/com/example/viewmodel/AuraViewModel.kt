package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.models.ActionExecutionStatus
import com.example.data.models.SpeechState
import com.example.data.models.ToolCallEvent
import com.example.data.models.VoiceConversationTurn
import com.example.network.AuraAIFactory
import com.example.tools.DeviceToolExecutor
import com.example.voice.VoiceManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AuraViewModel(application: Application) : AndroidViewModel(application) {

    val deviceToolExecutor = DeviceToolExecutor(application.applicationContext)

    val voiceManager = VoiceManager(application.applicationContext) { spokenText ->
        processUserCommand(spokenText)
    }

    val speechState: StateFlow<SpeechState> = voiceManager.speechState
    val partialSpeechText: StateFlow<String> = voiceManager.partialSpeechText
    val isAudioPermissionGranted: StateFlow<Boolean> = voiceManager.isAudioPermissionGranted

    private val _conversationTurns = MutableStateFlow<List<VoiceConversationTurn>>(emptyList())
    val conversationTurns: StateFlow<List<VoiceConversationTurn>> = _conversationTurns.asStateFlow()

    private val _pendingConfirmationEvent = MutableStateFlow<ToolCallEvent?>(null)
    val pendingConfirmationEvent: StateFlow<ToolCallEvent?> = _pendingConfirmationEvent.asStateFlow()

    private val _apiStatusMessage = MutableStateFlow<String?>("Aura Online")
    val apiStatusMessage: StateFlow<String?> = _apiStatusMessage.asStateFlow()

    private val _showSettingsSheet = MutableStateFlow(false)
    val showSettingsSheet: StateFlow<Boolean> = _showSettingsSheet.asStateFlow()

    init {
        // Initial welcoming entry
        addWelcomeTurn()
    }

    private fun addWelcomeTurn() {
        val welcomeTurn = VoiceConversationTurn(
            userSpeech = "",
            auraResponse = "Hello! I am Aura, your voice assistant. Try saying 'Turn on flashlight', 'WhatsApp Alex: I am late', or 'Play lo-fi on YouTube'."
        )
        _conversationTurns.value = listOf(welcomeTurn)
    }

    fun onPermissionResult(granted: Boolean) {
        voiceManager.updatePermissionState(granted)
    }

    fun toggleVoiceListening() {
        if (speechState.value == SpeechState.LISTENING) {
            voiceManager.stopListening()
        } else if (speechState.value == SpeechState.SPEAKING) {
            voiceManager.stopSpeaking()
        } else {
            voiceManager.startListening()
        }
    }

    fun processUserCommand(userText: String) {
        val trimmed = userText.trim()
        if (trimmed.isBlank()) return

        voiceManager.setSpeechState(SpeechState.PROCESSING)
        _apiStatusMessage.value = "Aura processing command..."

        viewModelScope.launch {
            try {
                val apiKey = BuildConfig.GEMINI_API_KEY
                if (apiKey.isBlank() || apiKey == "MY_GEMINI_API_KEY") {
                    handleApiKeyError(trimmed)
                    return@launch
                }

                val request = AuraAIFactory.createRequest(trimmed)
                val response = AuraAIFactory.apiService.generateContent(apiKey, request)

                val candidate = response.candidates?.firstOrNull()
                val parts = candidate?.content?.parts ?: emptyList()

                var spokenResponseText = ""
                var executedToolEvent: ToolCallEvent? = null

                // 1. Check for function call in parts
                val functionCallPart = parts.firstOrNull { it.functionCall != null }
                if (functionCallPart?.functionCall != null) {
                    val fnCall = functionCallPart.functionCall
                    val fnName = fnCall.name
                    val fnArgs = fnCall.args ?: emptyMap()

                    val toolEvent = deviceToolExecutor.executeToolCall(
                        functionName = fnName,
                        rawArgs = fnArgs,
                        rawPrompt = trimmed
                    )

                    if (toolEvent.isHighRisk && toolEvent.status == ActionExecutionStatus.PENDING_CONFIRMATION) {
                        _pendingConfirmationEvent.value = toolEvent
                        spokenResponseText = "This is a high risk operation. Please confirm if you want me to proceed with ${toolEvent.riskType.name.lowercase().replace("_", " ")}."
                    } else {
                        executedToolEvent = toolEvent
                        spokenResponseText = toolEvent.resultSummary
                    }
                } else {
                    // 2. Standard text response or missing info prompt
                    val textPart = parts.firstOrNull { !it.text.isNullOrEmpty() }
                    spokenResponseText = textPart?.text ?: "I heard: '$trimmed', but couldn't parse an action."
                }

                _apiStatusMessage.value = "Aura Ready"

                val turn = VoiceConversationTurn(
                    userSpeech = trimmed,
                    auraResponse = spokenResponseText,
                    toolCallEvent = executedToolEvent
                )

                _conversationTurns.value = _conversationTurns.value + turn

                // Speak Aura response aloud
                voiceManager.speakText(spokenResponseText)

            } catch (e: Exception) {
                e.printStackTrace()
                val errorMsg = "Sorry, I encountered a network error connecting to Gemini API: ${e.localizedMessage}"
                _apiStatusMessage.value = "API Connection Error"
                val errorTurn = VoiceConversationTurn(
                    userSpeech = trimmed,
                    auraResponse = errorMsg
                )
                _conversationTurns.value = _conversationTurns.value + errorTurn
                voiceManager.speakText(errorMsg)
            }
        }
    }

    private fun handleApiKeyError(userText: String) {
        val msg = "Gemini API key is not configured in secrets. Please set your key in AI Studio Secrets panel."
        _apiStatusMessage.value = "Key Required"
        val turn = VoiceConversationTurn(
            userSpeech = userText,
            auraResponse = msg
        )
        _conversationTurns.value = _conversationTurns.value + turn
        voiceManager.speakText(msg)
    }

    fun confirmPendingAction() {
        val event = _pendingConfirmationEvent.value ?: return
        val confirmedEvent = deviceToolExecutor.confirmAndExecute(event)
        _pendingConfirmationEvent.value = null

        val confirmationSpeech = confirmedEvent.resultSummary
        val turn = VoiceConversationTurn(
            userSpeech = "Confirmed ${event.functionName}",
            auraResponse = confirmationSpeech,
            toolCallEvent = confirmedEvent
        )
        _conversationTurns.value = _conversationTurns.value + turn
        voiceManager.speakText(confirmationSpeech)
    }

    fun cancelPendingAction() {
        val event = _pendingConfirmationEvent.value ?: return
        _pendingConfirmationEvent.value = null

        val cancelText = "Cancelled operation ${event.functionName}."
        val turn = VoiceConversationTurn(
            userSpeech = "Cancelled",
            auraResponse = cancelText
        )
        _conversationTurns.value = _conversationTurns.value + turn
        voiceManager.speakText(cancelText)
    }

    fun openSettingsSheet() {
        _showSettingsSheet.value = true
    }

    fun closeSettingsSheet() {
        _showSettingsSheet.value = false
    }

    fun clearHistory() {
        _conversationTurns.value = emptyList()
        addWelcomeTurn()
    }

    override fun onCleared() {
        super.onCleared()
        voiceManager.destroy()
    }
}
