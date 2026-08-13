package com.example.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.ToolCallEvent
import com.example.ui.theme.AuraDarkSurface
import com.example.ui.theme.AuraTextPrimary
import com.example.ui.theme.AuraTextSecondary
import com.example.ui.theme.AuraWarningAmber

@Composable
fun ConfirmationDialog(
    event: ToolCallEvent,
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCancel,
        containerColor = AuraDarkSurface,
        icon = {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = "Warning",
                tint = AuraWarningAmber
            )
        },
        title = {
            Text(
                text = "High-Risk Voice Confirmation Required",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = AuraTextPrimary
                )
            )
        },
        text = {
            Column {
                Text(
                    text = "Aura received a command requiring voice confirmation:",
                    style = MaterialTheme.typography.bodyMedium.copy(color = AuraTextSecondary)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "\"${event.rawUserPrompt}\"",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        color = AuraWarningAmber,
                        fontWeight = FontWeight.SemiBold
                    )
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Operation: ${event.riskType.name.replace("_", " ")}",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = AuraTextSecondary,
                        fontSize = 12.sp
                    )
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = AuraWarningAmber, contentColor = Color.Black),
                modifier = Modifier.testTag("confirm_high_risk_btn")
            ) {
                Text("Confirm & Execute", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onCancel,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AuraTextSecondary),
                modifier = Modifier.testTag("cancel_high_risk_btn")
            ) {
                Text("Cancel")
            }
        }
    )
}
