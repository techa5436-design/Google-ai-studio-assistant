package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AuraBorderGlow
import com.example.ui.theme.AuraDarkSurfaceVariant
import com.example.ui.theme.AuraPrimaryCyanGlow
import com.example.ui.theme.AuraTextPrimary

data class QuickPresetCommand(
    val icon: String,
    val text: String,
    val testTagId: String
)

val DEFAULT_QUICK_COMMANDS = listOf(
    QuickPresetCommand("⚡", "Turn on flashlight", "cmd_flashlight"),
    QuickPresetCommand("💬", "WhatsApp Alex: I'll be late by 10 mins", "cmd_whatsapp"),
    QuickPresetCommand("🎵", "Play lo-fi study music on YouTube", "cmd_youtube"),
    QuickPresetCommand("📞", "Call Mom", "cmd_call"),
    QuickPresetCommand("🔊", "Set volume to 80%", "cmd_volume"),
    QuickPresetCommand("📍", "Navigate to Central Park on Maps", "cmd_maps"),
    QuickPresetCommand("❓", "Send a WhatsApp message", "cmd_missing_info")
)

@Composable
fun QuickCommandChips(
    onSelectCommand: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.testTag("quick_command_chips_row")
    ) {
        items(DEFAULT_QUICK_COMMANDS, key = { it.testTagId }) { preset ->
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = AuraDarkSurfaceVariant,
                border = androidx.compose.foundation.BorderStroke(1.dp, AuraBorderGlow.copy(alpha = 0.3f)),
                modifier = Modifier.clickable { onSelectCommand(preset.text) }
            ) {
                Text(
                    text = "${preset.icon} ${preset.text}",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = AuraTextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}
