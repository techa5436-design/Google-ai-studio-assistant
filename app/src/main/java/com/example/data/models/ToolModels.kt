package com.example.data.models

enum class ToolType(val functionName: String, val displayName: String, val iconName: String) {
    WHATSAPP("send_whatsapp_message", "WhatsApp Message", "message"),
    LAUNCH_APP("launch_app_action", "Launch Application", "apps"),
    PHONE_SMS("phone_call_or_sms", "Call / SMS", "phone"),
    DEVICE_SETTINGS("control_device_settings", "Device Controls", "settings"),
    UNKNOWN("unknown", "System Action", "info")
}

enum class ActionExecutionStatus {
    EXECUTED,
    PENDING_CONFIRMATION,
    MISSING_INFO,
    FAILED
}

enum class HighRiskType {
    NONE,
    DELETE_FILES,
    MASS_BROADCAST,
    FINANCIAL_TRANSFER,
    CLEAR_LOGS
}

data class ToolCallEvent(
    val id: String = java.util.UUID.randomUUID().toString(),
    val timestamp: Long = System.currentTimeMillis(),
    val toolType: ToolType,
    val functionName: String,
    val rawUserPrompt: String,
    val arguments: Map<String, String>,
    val status: ActionExecutionStatus,
    val resultSummary: String,
    val isHighRisk: Boolean = false,
    val riskType: HighRiskType = HighRiskType.NONE
)

data class VoiceConversationTurn(
    val id: String = java.util.UUID.randomUUID().toString(),
    val timestamp: Long = System.currentTimeMillis(),
    val userSpeech: String,
    val auraResponse: String,
    val toolCallEvent: ToolCallEvent? = null
)

enum class SpeechState {
    IDLE,
    LISTENING,
    PROCESSING,
    SPEAKING
}
