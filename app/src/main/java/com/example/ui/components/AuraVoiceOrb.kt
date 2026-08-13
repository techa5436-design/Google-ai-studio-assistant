package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.SpeechState
import com.example.ui.theme.AuraDarkSurface
import com.example.ui.theme.AuraPrimaryCyan
import com.example.ui.theme.AuraPrimaryCyanGlow
import com.example.ui.theme.AuraSecondaryViolet
import com.example.ui.theme.AuraTertiaryPink
import com.example.ui.theme.AuraTextSecondary

@Composable
fun AuraVoiceOrb(
    speechState: SpeechState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "OrbPulse")

    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = when (speechState) {
            SpeechState.LISTENING -> 1.22f
            SpeechState.PROCESSING -> 1.10f
            SpeechState.SPEAKING -> 1.16f
            SpeechState.IDLE -> 1.04f
        },
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (speechState) {
                    SpeechState.LISTENING -> 800
                    SpeechState.PROCESSING -> 600
                    SpeechState.SPEAKING -> 1000
                    SpeechState.IDLE -> 2000
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    val orbGradient = when (speechState) {
        SpeechState.LISTENING -> Brush.radialGradient(
            colors = listOf(AuraPrimaryCyanGlow, AuraPrimaryCyan, AuraSecondaryViolet)
        )
        SpeechState.PROCESSING -> Brush.sweepGradient(
            colors = listOf(AuraSecondaryViolet, AuraTertiaryPink, AuraPrimaryCyan, AuraSecondaryViolet)
        )
        SpeechState.SPEAKING -> Brush.radialGradient(
            colors = listOf(AuraTertiaryPink, AuraSecondaryViolet, AuraPrimaryCyan)
        )
        SpeechState.IDLE -> Brush.radialGradient(
            colors = listOf(AuraPrimaryCyan, AuraSecondaryViolet, AuraDarkSurface)
        )
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(160.dp)
                .testTag("aura_voice_orb")
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick
                )
        ) {
            // Background animated aura wave circles
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .scale(pulseScale)
            ) {
                val center = Offset(size.width / 2, size.height / 2)
                val radius = size.minDimension / 2.2f

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            when (speechState) {
                                SpeechState.LISTENING -> AuraPrimaryCyanGlow.copy(alpha = 0.35f)
                                SpeechState.PROCESSING -> AuraSecondaryViolet.copy(alpha = 0.35f)
                                SpeechState.SPEAKING -> AuraTertiaryPink.copy(alpha = 0.35f)
                                SpeechState.IDLE -> AuraPrimaryCyan.copy(alpha = 0.15f)
                            },
                            Color.Transparent
                        )
                    ),
                    radius = radius * 1.35f,
                    center = center
                )
            }

            // Main Central Orb Sphere
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(110.dp)
                    .clip(CircleShape)
                    .background(orbGradient)
                    .border(2.dp, AuraPrimaryCyanGlow.copy(alpha = 0.8f), CircleShape)
            ) {
                Icon(
                    imageVector = when (speechState) {
                        SpeechState.LISTENING -> Icons.Default.Mic
                        SpeechState.PROCESSING -> Icons.Default.GraphicEq
                        SpeechState.SPEAKING -> Icons.Default.VolumeUp
                        SpeechState.IDLE -> Icons.Default.Mic
                    },
                    contentDescription = "Aura Voice Orb",
                    tint = Color.White,
                    modifier = Modifier.size(44.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // State Badge Text
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                AuraPrimaryCyan.copy(alpha = 0.4f)
            )
        ) {
            Text(
                text = when (speechState) {
                    SpeechState.LISTENING -> "Listening..."
                    SpeechState.PROCESSING -> "Aura Processing..."
                    SpeechState.SPEAKING -> "Speaking..."
                    SpeechState.IDLE -> "Tap to Speak"
                },
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp
                ),
                color = when (speechState) {
                    SpeechState.LISTENING -> AuraPrimaryCyanGlow
                    SpeechState.PROCESSING -> AuraSecondaryViolet
                    SpeechState.SPEAKING -> AuraTertiaryPink
                    SpeechState.IDLE -> AuraTextSecondary
                },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }
    }
}
