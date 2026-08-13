package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.ActionExecutionStatus
import com.example.data.models.ToolCallEvent
import com.example.data.models.ToolType
import com.example.ui.theme.AuraBorderColor
import com.example.ui.theme.AuraDarkSurfaceVariant
import com.example.ui.theme.AuraErrorRed
import com.example.ui.theme.AuraPrimaryCyan
import com.example.ui.theme.AuraSecondaryViolet
import com.example.ui.theme.AuraSuccessGreen
import com.example.ui.theme.AuraTextMuted
import com.example.ui.theme.AuraTextPrimary
import com.example.ui.theme.AuraTextSecondary
import com.example.ui.theme.AuraWarningAmber

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ToolExecutionCard(
    event: ToolCallEvent,
    onConfirmHighRisk: (() -> Unit)? = null,
    onCancelHighRisk: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val statusColor = when (event.status) {
        ActionExecutionStatus.EXECUTED -> AuraSuccessGreen
        ActionExecutionStatus.PENDING_CONFIRMATION -> AuraWarningAmber
        ActionExecutionStatus.MISSING_INFO -> AuraSecondaryViolet
        ActionExecutionStatus.FAILED -> AuraErrorRed
    }

    val iconVector = when (event.toolType) {
        ToolType.WHATSAPP -> Icons.AutoMirrored.Filled.Chat
        ToolType.LAUNCH_APP -> Icons.Default.Apps
        ToolType.PHONE_SMS -> Icons.Default.Phone
        ToolType.DEVICE_SETTINGS -> Icons.Default.Settings
        ToolType.UNKNOWN -> Icons.Default.Info
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = AuraDarkSurfaceVariant),
        border = androidx.compose.foundation.BorderStroke(1.dp, statusColor.copy(alpha = 0.5f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("tool_execution_card_${event.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header Row: Tool Type Badge + Function Name + Status Pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(32.dp)
                            .background(statusColor.copy(alpha = 0.2f), CircleShape)
                    ) {
                        Icon(
                            imageVector = iconVector,
                            contentDescription = event.toolType.displayName,
                            tint = statusColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Text(
                            text = event.toolType.displayName,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = AuraTextPrimary
                            )
                        )
                        Text(
                            text = event.functionName,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = AuraTextMuted,
                                fontSize = 11.sp
                            )
                        )
                    }
                }

                // Status Pill
                Surface(
                    shape = CircleShape,
                    color = statusColor.copy(alpha = 0.15f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, statusColor.copy(alpha = 0.4f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = when (event.status) {
                                ActionExecutionStatus.EXECUTED -> Icons.Default.CheckCircle
                                ActionExecutionStatus.PENDING_CONFIRMATION -> Icons.Default.Warning
                                ActionExecutionStatus.MISSING_INFO -> Icons.Default.HelpOutline
                                ActionExecutionStatus.FAILED -> Icons.Default.Error
                            },
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = when (event.status) {
                                ActionExecutionStatus.EXECUTED -> "Executed"
                                ActionExecutionStatus.PENDING_CONFIRMATION -> "Needs Voice Confirm"
                                ActionExecutionStatus.MISSING_INFO -> "Missing Detail"
                                ActionExecutionStatus.FAILED -> "Failed"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = statusColor
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Summary text
            Text(
                text = event.resultSummary,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = AuraTextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            )

            // Argument Key-Value Chips
            if (event.arguments.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    event.arguments.forEach { (key, value) ->
                        if (value.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = AuraBorderColor.copy(alpha = 0.5f)
                            ) {
                                Text(
                                    text = "$key: $value",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = AuraPrimaryCyan,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // High-risk Confirmation Action Buttons
            if (event.status == ActionExecutionStatus.PENDING_CONFIRMATION && onConfirmHighRisk != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = { onCancelHighRisk?.invoke() },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AuraTextSecondary)
                    ) {
                        Text("Cancel")
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = { onConfirmHighRisk() },
                        colors = ButtonDefaults.buttonColors(containerColor = AuraWarningAmber, contentColor = Color.Black)
                    ) {
                        Text("Confirm Action", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
