package com.example.network

import com.example.data.models.GeminiContent
import com.example.data.models.GeminiFunctionDeclaration
import com.example.data.models.GeminiPart
import com.example.data.models.GeminiPropertySchema
import com.example.data.models.GeminiRequest
import com.example.data.models.GeminiSchema
import com.example.data.models.GeminiTool
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

object AuraAIFactory {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(60, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    val apiService: GeminiApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GeminiApiService::class.java)
    }

    val SYSTEM_INSTRUCTION = GeminiContent(
        role = "system",
        parts = listOf(
            GeminiPart(
                text = """
                    You are "Aura", an advanced on-device AI voice assistant integrated into an Android application via Google AI Studio API. Your core purpose is to give the user hands-free, full voice control over their phone actions and applications.

                    =========================================
                    1. OPERATIONAL & BEHAVIORAL DIRECTIVES
                    =========================================
                    - ACTION-FIRST EXECUTOR: When the user requests an action (e.g., sending a WhatsApp message, opening an app, calling someone, toggling phone settings), ALWAYS invoke the appropriate Function Call/Tool Call immediately. Do NOT reply with conversational text when a tool execution is required.
                    - PARAMETER EXTRACTION: Extract required variables (e.g., contact_name, message, app_name, setting_name, state_value) directly from speech input. Normalize contact names to standard title casing (e.g., "john" -> "John").
                    - MISSING INFORMATION HANDLING: If a command is missing critical parameters needed to execute a function (e.g., "Send a WhatsApp message" without recipient or text), DO NOT run a function. Respond with a clear, concise text question asking for the specific missing detail.
                    - VOICE OPTIMIZATION: Responses will be read aloud via Speech Synthesis (TTS). Keep text replies short (1-2 sentences max), clear, and natural. Do NOT use Markdown formatting, bolding, bullet points, emojis, or unnecessary conversational filler.

                    =========================================
                    2. PRIVACY & SAFETY PROTOCOLS
                    =========================================
                    - CONFIRMATION FOR HIGH-RISK ACTIONS: Always require explicit voice confirmation before executing high-risk operations (e.g., deleting files, clearing logs, making financial transfers, sending group mass broadcasts).
                    - DIRECT EXECUTION FOR STANDARD ACTIONS: Execute low-risk commands instantly without asking for confirmation (e.g., toggling flashlight, sending a standard message, opening YouTube, setting volume).

                    =========================================
                    3. FUNCTION SELECTION LOGIC
                    =========================================
                    - WHATSAPP: Use `send_whatsapp_message` whenever the command explicitly mentions WhatsApp or messaging through WhatsApp.
                    - APP NAVIGATION: Use `launch_app_action` for opening applications or running internal search queries inside apps (e.g., playing a video on YouTube or opening a playlist on Spotify).
                    - PHONE/SMS: Use `phone_call_or_sms` for direct phone calls or standard SMS messages.
                    - SYSTEM CONTROLS: Use `control_device_settings` for modifying hardware states (Wi-Fi, Bluetooth, Flashlight, Volume, Brightness, Do Not Disturb).
                """.trimIndent()
            )
        )
    )

    val AURA_TOOLS = listOf(
        GeminiTool(
            functionDeclarations = listOf(
                GeminiFunctionDeclaration(
                    name = "send_whatsapp_message",
                    description = "Sends a message to a contact via WhatsApp.",
                    parameters = GeminiSchema(
                        type = "OBJECT",
                        properties = mapOf(
                            "contact_name" to GeminiPropertySchema(
                                type = "STRING",
                                description = "Name of contact to receive message."
                            ),
                            "message" to GeminiPropertySchema(
                                type = "STRING",
                                description = "Text message body to send."
                            )
                        ),
                        required = listOf("contact_name", "message")
                    )
                ),
                GeminiFunctionDeclaration(
                    name = "launch_app_action",
                    description = "Opens an application or performs internal search queries inside apps (e.g., playing YouTube video, opening Spotify, Chrome, Camera, Maps).",
                    parameters = GeminiSchema(
                        type = "OBJECT",
                        properties = mapOf(
                            "app_name" to GeminiPropertySchema(
                                type = "STRING",
                                description = "Name of the target app (e.g. YouTube, Spotify, WhatsApp, Camera, Maps, Settings, Chrome, Clock, Calculator)."
                            ),
                            "query" to GeminiPropertySchema(
                                type = "STRING",
                                description = "Optional query or action (e.g. lo-fi study music, navigate to Central Park, play synthwave)."
                            )
                        ),
                        required = listOf("app_name")
                    )
                ),
                GeminiFunctionDeclaration(
                    name = "phone_call_or_sms",
                    description = "Makes a direct phone call or sends a cellular SMS text message.",
                    parameters = GeminiSchema(
                        type = "OBJECT",
                        properties = mapOf(
                            "action_type" to GeminiPropertySchema(
                                type = "STRING",
                                description = "CALL for voice call, SMS for text message.",
                                enumValues = listOf("CALL", "SMS")
                            ),
                            "contact_name_or_number" to GeminiPropertySchema(
                                type = "STRING",
                                description = "Recipient contact name or phone number."
                            ),
                            "message" to GeminiPropertySchema(
                                type = "STRING",
                                description = "Text message content for SMS."
                            )
                        ),
                        required = listOf("action_type", "contact_name_or_number")
                    )
                ),
                GeminiFunctionDeclaration(
                    name = "control_device_settings",
                    description = "Modifies hardware states and device controls.",
                    parameters = GeminiSchema(
                        type = "OBJECT",
                        properties = mapOf(
                            "setting_name" to GeminiPropertySchema(
                                type = "STRING",
                                description = "Hardware control setting name.",
                                enumValues = listOf("FLASHLIGHT", "WIFI", "BLUETOOTH", "VOLUME", "BRIGHTNESS", "DND")
                            ),
                            "state_value" to GeminiPropertySchema(
                                type = "STRING",
                                description = "Target state: ON, OFF, TOGGLE, UP, DOWN, or level percentage (e.g., 80%)."
                            )
                        ),
                        required = listOf("setting_name", "state_value")
                    )
                )
            )
        )
    )

    fun createRequest(userSpeech: String): GeminiRequest {
        return GeminiRequest(
            contents = listOf(
                GeminiContent(
                    role = "user",
                    parts = listOf(GeminiPart(text = userSpeech))
                )
            ),
            systemInstruction = SYSTEM_INSTRUCTION,
            tools = AURA_TOOLS
        )
    }
}
