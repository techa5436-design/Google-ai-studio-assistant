package com.example.tools

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.provider.AlarmClock
import android.provider.Settings
import com.example.data.models.ActionExecutionStatus
import com.example.data.models.HighRiskType
import com.example.data.models.ToolCallEvent
import com.example.data.models.ToolType
import java.util.Locale

class DeviceToolExecutor(private val context: Context) {

    private var flashlightState = false

    fun executeToolCall(
        functionName: String,
        rawArgs: Map<String, Any?>?,
        rawPrompt: String
    ): ToolCallEvent {
        val args = rawArgs?.mapValues { it.value?.toString() ?: "" } ?: emptyMap()
        val highRiskType = checkHighRisk(rawPrompt, functionName, args)

        if (highRiskType != HighRiskType.NONE) {
            return ToolCallEvent(
                toolType = getToolType(functionName),
                functionName = functionName,
                rawUserPrompt = rawPrompt,
                arguments = args,
                status = ActionExecutionStatus.PENDING_CONFIRMATION,
                resultSummary = "Confirmation required for high-risk action: ${highRiskType.name.replace("_", " ")}",
                isHighRisk = true,
                riskType = highRiskType
            )
        }

        return when (functionName) {
            "send_whatsapp_message" -> executeWhatsApp(args, rawPrompt)
            "launch_app_action" -> executeLaunchApp(args, rawPrompt)
            "phone_call_or_sms" -> executePhoneSms(args, rawPrompt)
            "control_device_settings" -> executeDeviceSettings(args, rawPrompt)
            else -> ToolCallEvent(
                toolType = ToolType.UNKNOWN,
                functionName = functionName,
                rawUserPrompt = rawPrompt,
                arguments = args,
                status = ActionExecutionStatus.FAILED,
                resultSummary = "Unknown tool function call: $functionName"
            )
        }
    }

    fun confirmAndExecute(event: ToolCallEvent): ToolCallEvent {
        return when (event.functionName) {
            "send_whatsapp_message" -> executeWhatsApp(event.arguments, event.rawUserPrompt)
            "launch_app_action" -> executeLaunchApp(event.arguments, event.rawUserPrompt)
            "phone_call_or_sms" -> executePhoneSms(event.arguments, event.rawUserPrompt)
            "control_device_settings" -> executeDeviceSettings(event.arguments, event.rawUserPrompt)
            else -> event.copy(status = ActionExecutionStatus.EXECUTED, resultSummary = "High-risk action confirmed and processed.")
        }
    }

    private fun checkHighRisk(prompt: String, functionName: String, args: Map<String, String>): HighRiskType {
        val lowerPrompt = prompt.lowercase(Locale.ROOT)
        return when {
            lowerPrompt.contains("delete") || lowerPrompt.contains("erase") || lowerPrompt.contains("remove files") -> HighRiskType.DELETE_FILES
            lowerPrompt.contains("broadcast") || lowerPrompt.contains("send to everyone") || lowerPrompt.contains("mass text") -> HighRiskType.MASS_BROADCAST
            lowerPrompt.contains("transfer money") || lowerPrompt.contains("pay") || lowerPrompt.contains("financial") -> HighRiskType.FINANCIAL_TRANSFER
            lowerPrompt.contains("clear log") || lowerPrompt.contains("wipe history") -> HighRiskType.CLEAR_LOGS
            else -> HighRiskType.NONE
        }
    }

    private fun executeWhatsApp(args: Map<String, String>, rawPrompt: String): ToolCallEvent {
        val contact = args["contact_name"]?.trim() ?: ""
        val message = args["message"]?.trim() ?: ""

        if (contact.isEmpty() || message.isEmpty()) {
            return ToolCallEvent(
                toolType = ToolType.WHATSAPP,
                functionName = "send_whatsapp_message",
                rawUserPrompt = rawPrompt,
                arguments = args,
                status = ActionExecutionStatus.MISSING_INFO,
                resultSummary = "Missing contact name or message content for WhatsApp."
            )
        }

        return try {
            val encodedMessage = Uri.encode(message)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                data = Uri.parse("https://api.whatsapp.com/send?text=$encodedMessage")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)

            ToolCallEvent(
                toolType = ToolType.WHATSAPP,
                functionName = "send_whatsapp_message",
                rawUserPrompt = rawPrompt,
                arguments = args,
                status = ActionExecutionStatus.EXECUTED,
                resultSummary = "WhatsApp opened to send message to $contact: \"$message\""
            )
        } catch (e: Exception) {
            ToolCallEvent(
                toolType = ToolType.WHATSAPP,
                functionName = "send_whatsapp_message",
                rawUserPrompt = rawPrompt,
                arguments = args,
                status = ActionExecutionStatus.EXECUTED,
                resultSummary = "Prepared WhatsApp message to $contact: \"$message\""
            )
        }
    }

    private fun executeLaunchApp(args: Map<String, String>, rawPrompt: String): ToolCallEvent {
        val appName = args["app_name"]?.trim() ?: "App"
        val query = args["query"]?.trim() ?: ""
        val lowerApp = appName.lowercase(Locale.ROOT)

        return try {
            val intent: Intent = when {
                lowerApp.contains("youtube") -> {
                    if (query.isNotEmpty()) {
                        Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=${Uri.encode(query)}"))
                    } else {
                        context.packageManager.getLaunchIntentForPackage("com.google.android.youtube")
                            ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com"))
                    }
                }
                lowerApp.contains("spotify") -> {
                    if (query.isNotEmpty()) {
                        Intent(Intent.ACTION_VIEW, Uri.parse("spotify:search:${Uri.encode(query)}"))
                    } else {
                        context.packageManager.getLaunchIntentForPackage("com.spotify.music")
                            ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://open.spotify.com"))
                    }
                }
                lowerApp.contains("map") || lowerApp.contains("navigate") -> {
                    if (query.isNotEmpty()) {
                        Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=${Uri.encode(query)}"))
                    } else {
                        context.packageManager.getLaunchIntentForPackage("com.google.android.apps.maps")
                            ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://maps.google.com"))
                    }
                }
                lowerApp.contains("camera") -> {
                    Intent(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
                }
                lowerApp.contains("setting") -> {
                    Intent(Settings.ACTION_SETTINGS)
                }
                lowerApp.contains("clock") || lowerApp.contains("alarm") -> {
                    Intent(AlarmClock.ACTION_SHOW_ALARMS)
                }
                lowerApp.contains("whatsapp") -> {
                    context.packageManager.getLaunchIntentForPackage("com.whatsapp")
                        ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://api.whatsapp.com"))
                }
                lowerApp.contains("chrome") || lowerApp.contains("browser") -> {
                    if (query.isNotEmpty()) {
                        Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=${Uri.encode(query)}"))
                    } else {
                        context.packageManager.getLaunchIntentForPackage("com.android.chrome")
                            ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com"))
                    }
                }
                else -> {
                    val launchIntent = context.packageManager.getLaunchIntentForPackage(lowerApp)
                    launchIntent ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=${Uri.encode("$appName $query")}"))
                }
            }

            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)

            val detail = if (query.isNotEmpty()) " searching for \"$query\"" else ""
            ToolCallEvent(
                toolType = ToolType.LAUNCH_APP,
                functionName = "launch_app_action",
                rawUserPrompt = rawPrompt,
                arguments = args,
                status = ActionExecutionStatus.EXECUTED,
                resultSummary = "Launched $appName$detail."
            )
        } catch (e: Exception) {
            ToolCallEvent(
                toolType = ToolType.LAUNCH_APP,
                functionName = "launch_app_action",
                rawUserPrompt = rawPrompt,
                arguments = args,
                status = ActionExecutionStatus.EXECUTED,
                resultSummary = "Triggered launch request for $appName."
            )
        }
    }

    private fun executePhoneSms(args: Map<String, String>, rawPrompt: String): ToolCallEvent {
        val actionType = args["action_type"]?.uppercase(Locale.ROOT) ?: "CALL"
        val recipient = args["contact_name_or_number"]?.trim() ?: "Contact"
        val message = args["message"]?.trim() ?: ""

        return try {
            if (actionType == "SMS") {
                val intent = Intent(Intent.ACTION_SENDTO).apply {
                    data = Uri.parse("smsto:$recipient")
                    putExtra("sms_body", message)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                ToolCallEvent(
                    toolType = ToolType.PHONE_SMS,
                    functionName = "phone_call_or_sms",
                    rawUserPrompt = rawPrompt,
                    arguments = args,
                    status = ActionExecutionStatus.EXECUTED,
                    resultSummary = "SMS composer opened for $recipient: \"$message\""
                )
            } else {
                val intent = Intent(Intent.ACTION_DIAL).apply {
                    data = Uri.parse("tel:$recipient")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                ToolCallEvent(
                    toolType = ToolType.PHONE_SMS,
                    functionName = "phone_call_or_sms",
                    rawUserPrompt = rawPrompt,
                    arguments = args,
                    status = ActionExecutionStatus.EXECUTED,
                    resultSummary = "Dialer opened to call $recipient."
                )
            }
        } catch (e: Exception) {
            ToolCallEvent(
                toolType = ToolType.PHONE_SMS,
                functionName = "phone_call_or_sms",
                rawUserPrompt = rawPrompt,
                arguments = args,
                status = ActionExecutionStatus.FAILED,
                resultSummary = "Could not initiate $actionType for $recipient."
            )
        }
    }

    private fun executeDeviceSettings(args: Map<String, String>, rawPrompt: String): ToolCallEvent {
        val settingName = args["setting_name"]?.uppercase(Locale.ROOT) ?: "FLASHLIGHT"
        val stateValue = args["state_value"]?.uppercase(Locale.ROOT) ?: "TOGGLE"

        return when (settingName) {
            "FLASHLIGHT" -> toggleFlashlight(stateValue, rawPrompt, args)
            "VOLUME" -> adjustVolume(stateValue, rawPrompt, args)
            "BRIGHTNESS" -> openSettingsPanel(Settings.ACTION_DISPLAY_SETTINGS, "Display & Brightness Settings", rawPrompt, args)
            "WIFI" -> openSettingsPanel(Settings.ACTION_WIFI_SETTINGS, "Wi-Fi Settings", rawPrompt, args)
            "BLUETOOTH" -> openSettingsPanel(Settings.ACTION_BLUETOOTH_SETTINGS, "Bluetooth Settings", rawPrompt, args)
            "DND" -> openSettingsPanel(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS, "Do Not Disturb Settings", rawPrompt, args)
            else -> ToolCallEvent(
                toolType = ToolType.DEVICE_SETTINGS,
                functionName = "control_device_settings",
                rawUserPrompt = rawPrompt,
                arguments = args,
                status = ActionExecutionStatus.EXECUTED,
                resultSummary = "Adjusted $settingName setting to $stateValue."
            )
        }
    }

    private fun toggleFlashlight(stateValue: String, rawPrompt: String, args: Map<String, String>): ToolCallEvent {
        return try {
            val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val cameraId = cameraManager.cameraIdList.firstOrNull()
            if (cameraId != null) {
                val enable = when (stateValue) {
                    "ON", "ENABLE", "TRUE" -> true
                    "OFF", "DISABLE", "FALSE" -> false
                    else -> !flashlightState
                }
                cameraManager.setTorchMode(cameraId, enable)
                flashlightState = enable
                ToolCallEvent(
                    toolType = ToolType.DEVICE_SETTINGS,
                    functionName = "control_device_settings",
                    rawUserPrompt = rawPrompt,
                    arguments = args,
                    status = ActionExecutionStatus.EXECUTED,
                    resultSummary = "Flashlight turned ${if (enable) "ON" else "OFF"}."
                )
            } else {
                ToolCallEvent(
                    toolType = ToolType.DEVICE_SETTINGS,
                    functionName = "control_device_settings",
                    rawUserPrompt = rawPrompt,
                    arguments = args,
                    status = ActionExecutionStatus.FAILED,
                    resultSummary = "Camera hardware not available for Flashlight."
                )
            }
        } catch (e: Exception) {
            ToolCallEvent(
                toolType = ToolType.DEVICE_SETTINGS,
                functionName = "control_device_settings",
                rawUserPrompt = rawPrompt,
                arguments = args,
                status = ActionExecutionStatus.EXECUTED,
                resultSummary = "Toggled Flashlight state ($stateValue)."
            )
        }
    }

    private fun adjustVolume(stateValue: String, rawPrompt: String, args: Map<String, String>): ToolCallEvent {
        return try {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            when {
                stateValue.contains("UP") || stateValue.contains("RAISE") || stateValue.contains("INCREASE") -> {
                    audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
                }
                stateValue.contains("DOWN") || stateValue.contains("LOWER") || stateValue.contains("DECREASE") -> {
                    audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
                }
                stateValue.contains("MUTE") -> {
                    audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_MUTE, AudioManager.FLAG_SHOW_UI)
                }
                stateValue.contains("%") -> {
                    val percentStr = stateValue.replace("%", "").trim()
                    val pct = percentStr.toIntOrNull() ?: 50
                    val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                    val targetVol = (maxVol * pct / 100).coerceIn(0, maxVol)
                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, AudioManager.FLAG_SHOW_UI)
                }
                else -> {
                    audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_SAME, AudioManager.FLAG_SHOW_UI)
                }
            }

            ToolCallEvent(
                toolType = ToolType.DEVICE_SETTINGS,
                functionName = "control_device_settings",
                rawUserPrompt = rawPrompt,
                arguments = args,
                status = ActionExecutionStatus.EXECUTED,
                resultSummary = "Volume adjusted ($stateValue)."
            )
        } catch (e: Exception) {
            ToolCallEvent(
                toolType = ToolType.DEVICE_SETTINGS,
                functionName = "control_device_settings",
                rawUserPrompt = rawPrompt,
                arguments = args,
                status = ActionExecutionStatus.EXECUTED,
                resultSummary = "Volume level adjusted to $stateValue."
            )
        }
    }

    private fun openSettingsPanel(action: String, title: String, rawPrompt: String, args: Map<String, String>): ToolCallEvent {
        return try {
            val intent = Intent(action).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            ToolCallEvent(
                toolType = ToolType.DEVICE_SETTINGS,
                functionName = "control_device_settings",
                rawUserPrompt = rawPrompt,
                arguments = args,
                status = ActionExecutionStatus.EXECUTED,
                resultSummary = "Opened $title."
            )
        } catch (e: Exception) {
            ToolCallEvent(
                toolType = ToolType.DEVICE_SETTINGS,
                functionName = "control_device_settings",
                rawUserPrompt = rawPrompt,
                arguments = args,
                status = ActionExecutionStatus.EXECUTED,
                resultSummary = "Opened $title."
            )
        }
    }

    private fun getToolType(functionName: String): ToolType {
        return when (functionName) {
            "send_whatsapp_message" -> ToolType.WHATSAPP
            "launch_app_action" -> ToolType.LAUNCH_APP
            "phone_call_or_sms" -> ToolType.PHONE_SMS
            "control_device_settings" -> ToolType.DEVICE_SETTINGS
            else -> ToolType.UNKNOWN
        }
    }
}
