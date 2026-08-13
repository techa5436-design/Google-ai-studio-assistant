package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.models.SpeechState
import com.example.data.models.VoiceConversationTurn
import com.example.ui.components.AuraVoiceOrb
import com.example.ui.components.ConfirmationDialog
import com.example.ui.components.QuickCommandChips
import com.example.ui.components.SettingsSheet
import com.example.ui.components.ToolExecutionCard
import com.example.ui.theme.AuraBorderColor
import com.example.ui.theme.AuraDarkBackground
import com.example.ui.theme.AuraDarkSurface
import com.example.ui.theme.AuraDarkSurfaceHeader
import com.example.ui.theme.AuraDarkSurfaceVariant
import com.example.ui.theme.AuraPrimaryCyan
import com.example.ui.theme.AuraPrimaryCyanGlow
import com.example.ui.theme.AuraSecondaryViolet
import com.example.ui.theme.AuraSuccessGreen
import com.example.ui.theme.AuraTertiaryPink
import com.example.ui.theme.AuraTextMuted
import com.example.ui.theme.AuraTextPrimary
import com.example.ui.theme.AuraTextSecondary
import com.example.viewmodel.AuraViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuraHomeScreen(
    viewModel: AuraViewModel
) {
    val context = LocalContext.current
    val speechState by viewModel.speechState.collectAsState()
    val partialSpeechText by viewModel.partialSpeechText.collectAsState()
    val isAudioPermissionGranted by viewModel.isAudioPermissionGranted.collectAsState()
    val conversationTurns by viewModel.conversationTurns.collectAsState()
    val pendingConfirmationEvent by viewModel.pendingConfirmationEvent.collectAsState()
    val apiStatusMessage by viewModel.apiStatusMessage.collectAsState()
    val showSettingsSheet by viewModel.showSettingsSheet.collectAsState()

    var manualTextInput by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    // Permission launcher for Microphone
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        viewModel.onPermissionResult(isGranted)
    }

    LaunchedEffect(Unit) {
        val hasMicPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        viewModel.onPermissionResult(hasMicPermission)
    }

    // Auto-scroll list when turns update
    LaunchedEffect(conversationTurns.size) {
        if (conversationTurns.isNotEmpty()) {
            listState.animateScrollToItem(conversationTurns.size - 1)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(AuraPrimaryCyan.copy(alpha = 0.2f))
                                .border(1.dp, AuraPrimaryCyanGlow, CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Psychology,
                                contentDescription = "Aura AI Logo",
                                tint = AuraPrimaryCyanGlow,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "AURA VOICE",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.2.sp,
                                    color = AuraTextPrimary
                                )
                            )
                            Text(
                                text = apiStatusMessage ?: "Online",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = AuraSuccessGreen,
                                    fontSize = 10.sp
                                )
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.openSettingsSheet() },
                        modifier = Modifier.testTag("open_settings_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = AuraTextSecondary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = AuraDarkSurfaceHeader
                )
            )
        },
        containerColor = AuraDarkBackground
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Permission Banner if Mic permission is missing
            if (!isAudioPermissionGranted) {
                Surface(
                    color = AuraDarkSurfaceVariant,
                    border = androidx.compose.foundation.BorderStroke(1.dp, AuraPrimaryCyan.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().padding(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.Default.MicOff,
                                contentDescription = null,
                                tint = AuraPrimaryCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Grant microphone access for full hands-free voice control.",
                                style = MaterialTheme.typography.bodySmall.copy(color = AuraTextPrimary, fontSize = 12.sp)
                            )
                        }
                        Button(
                            onClick = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                            colors = ButtonDefaults.buttonColors(containerColor = AuraPrimaryCyan),
                            modifier = Modifier.testTag("grant_mic_permission_btn")
                        ) {
                            Text("Enable Mic", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Central Voice Orb Visualization
            Spacer(modifier = Modifier.height(10.dp))
            AuraVoiceOrb(
                speechState = speechState,
                onClick = {
                    if (!isAudioPermissionGranted) {
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    } else {
                        viewModel.toggleVoiceListening()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            // Partial Speech Transcription
            if (partialSpeechText.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AuraDarkSurfaceVariant.copy(alpha = 0.8f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, AuraPrimaryCyan.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "\"$partialSpeechText\"",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = AuraPrimaryCyanGlow,
                            fontWeight = FontWeight.Medium
                        ),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Quick Preset Command Chips
            QuickCommandChips(
                onSelectCommand = { cmd -> viewModel.processUserCommand(cmd) }
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Conversation & Activity Stream
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("conversation_turns_list")
            ) {
                items(conversationTurns, key = { it.id }) { turn ->
                    ConversationTurnItem(
                        turn = turn,
                        onConfirmHighRisk = { viewModel.confirmPendingAction() },
                        onCancelHighRisk = { viewModel.cancelPendingAction() }
                    )
                }
            }

            // Bottom Command Bar
            Surface(
                color = AuraDarkSurfaceHeader,
                border = androidx.compose.foundation.BorderStroke(1.dp, AuraBorderColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    OutlinedTextField(
                        value = manualTextInput,
                        onValueChange = { manualTextInput = it },
                        placeholder = { Text("Ask Aura or type a command...", color = AuraTextMuted, fontSize = 13.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AuraPrimaryCyan,
                            unfocusedBorderColor = AuraBorderColor,
                            focusedTextColor = AuraTextPrimary,
                            unfocusedTextColor = AuraTextPrimary,
                            focusedContainerColor = AuraDarkSurface,
                            unfocusedContainerColor = AuraDarkSurface
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (manualTextInput.isNotBlank()) {
                                    viewModel.processUserCommand(manualTextInput)
                                    manualTextInput = ""
                                }
                            }
                        ),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("manual_command_input")
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    if (manualTextInput.isNotBlank()) {
                        IconButton(
                            onClick = {
                                viewModel.processUserCommand(manualTextInput)
                                manualTextInput = ""
                            },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(AuraPrimaryCyan)
                                .testTag("send_command_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send Command",
                                tint = AuraDarkBackground
                            )
                        }
                    } else {
                        FloatingActionButton(
                            onClick = {
                                if (!isAudioPermissionGranted) {
                                    permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                } else {
                                    viewModel.toggleVoiceListening()
                                }
                            },
                            containerColor = when (speechState) {
                                SpeechState.LISTENING -> AuraPrimaryCyanGlow
                                SpeechState.PROCESSING -> AuraSecondaryViolet
                                SpeechState.SPEAKING -> AuraTertiaryPink
                                SpeechState.IDLE -> AuraPrimaryCyan
                            },
                            contentColor = AuraDarkBackground,
                            shape = CircleShape,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("mic_fab_btn")
                        ) {
                            Icon(
                                imageVector = when (speechState) {
                                    SpeechState.LISTENING -> Icons.Default.Mic
                                    SpeechState.PROCESSING -> Icons.Default.GraphicEq
                                    SpeechState.SPEAKING -> Icons.Default.VolumeUp
                                    SpeechState.IDLE -> Icons.Default.Mic
                                },
                                contentDescription = "Voice Mic"
                            )
                        }
                    }
                }
            }
        }
    }

    // High Risk Confirmation Dialog
    pendingConfirmationEvent?.let { event ->
        ConfirmationDialog(
            event = event,
            onConfirm = { viewModel.confirmPendingAction() },
            onCancel = { viewModel.cancelPendingAction() }
        )
    }

    // Settings Bottom Sheet
    if (showSettingsSheet) {
        SettingsSheet(
            onDismiss = { viewModel.closeSettingsSheet() },
            onClearHistory = { viewModel.clearHistory() }
        )
    }
}

@Composable
fun ConversationTurnItem(
    turn: VoiceConversationTurn,
    onConfirmHighRisk: () -> Unit,
    onCancelHighRisk: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        // User Speech Bubble (Right Aligned)
        if (turn.userSpeech.isNotBlank()) {
            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 40.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp),
                    color = AuraDarkSurfaceVariant,
                    border = androidx.compose.foundation.BorderStroke(1.dp, AuraPrimaryCyan.copy(alpha = 0.3f))
                ) {
                    Text(
                        text = turn.userSpeech,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = AuraTextPrimary,
                            fontSize = 13.sp
                        ),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Aura Response Bubble (Left Aligned)
        if (turn.auraResponse.isNotBlank()) {
            Row(
                horizontalArrangement = Arrangement.Start,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 40.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp, 16.dp, 16.dp, 4.dp),
                    color = AuraDarkSurfaceHeader,
                    border = androidx.compose.foundation.BorderStroke(1.dp, AuraSecondaryViolet.copy(alpha = 0.4f))
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(AuraSecondaryViolet.copy(alpha = 0.2f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Psychology,
                                contentDescription = "Aura",
                                tint = AuraSecondaryViolet,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = turn.auraResponse,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = AuraTextPrimary,
                                fontSize = 13.sp,
                                lineHeight = 18.sp
                            )
                        )
                    }
                }
            }
        }

        // Executed Tool Card below Aura response
        turn.toolCallEvent?.let { toolEvent ->
            Spacer(modifier = Modifier.height(8.dp))
            ToolExecutionCard(
                event = toolEvent,
                onConfirmHighRisk = onConfirmHighRisk,
                onCancelHighRisk = onCancelHighRisk
            )
        }
    }
}
