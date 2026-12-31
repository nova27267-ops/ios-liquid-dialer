package com.liquidglass.dialer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liquidglass.dialer.telecom.CallManager
import com.liquidglass.dialer.telecom.SimpleCallState
import com.liquidglass.dialer.ui.LiquidAuroraBackground
import com.liquidglass.dialer.ui.LiquidGlassDialButton
import com.liquidglass.dialer.ui.SlideToAnswerGlassPill
import com.liquidglass.dialer.ui.liquidGlass
import kotlinx.coroutines.delay

class CallActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setShowWhenLocked(true)
        setTurnScreenOn(true)

        setContent {
            val state by CallManager.uiState.collectAsState()

            LaunchedEffect(state.state) {
                if (state.state == SimpleCallState.DISCONNECTED || state.state == SimpleCallState.IDLE) {
                    delay(650)
                    finish()
                }
            }

            LiquidCallScreen(
                callerName = state.callerName.ifBlank { state.phoneNumber.ifBlank { "Unknown" } },
                phoneNumber = state.phoneNumber,
                callState = state.state,
                connectTimeMillis = state.connectTimeMillis,
                isMuted = state.isMuted,
                isSpeakerOn = state.isSpeakerOn,
                isOnHold = state.isOnHold
            )
        }
    }
}

@Composable
private fun LiquidCallScreen(
    callerName: String,
    phoneNumber: String,
    callState: SimpleCallState,
    connectTimeMillis: Long,
    isMuted: Boolean,
    isSpeakerOn: Boolean,
    isOnHold: Boolean
) {
    var elapsedSec by remember { mutableLongStateOf(0L) }
    var showKeypad by remember { mutableStateOf(false) }

    LaunchedEffect(callState, connectTimeMillis) {
        while (callState == SimpleCallState.ACTIVE) {
            val start = if (connectTimeMillis > 0L) connectTimeMillis else System.currentTimeMillis()
            elapsedSec = ((System.currentTimeMillis() - start) / 1000L).coerceAtLeast(0L)
            delay(1000)
        }
    }

    val statusText = when (callState) {
        SimpleCallState.RINGING -> "Incoming Call"
        SimpleCallState.DIALING -> "Calling..."
        SimpleCallState.CONNECTING -> "Connecting..."
        SimpleCallState.HOLDING -> "On Hold"
        SimpleCallState.DISCONNECTED -> "Call Ended"
        SimpleCallState.ACTIVE -> String.format("%02d:%02d", elapsedSec / 60, elapsedSec % 60)
        SimpleCallState.IDLE -> ""
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LiquidAuroraBackground(isCallScreen = true)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 36.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(96.dp)
                        .liquidGlass(shape = CircleShape, fillAlpha = 0.22f, borderAlpha = 0.6f)
                ) {
                    Text(
                        text = callerName.firstOrNull()?.uppercase() ?: "#",
                        color = Color.White,
                        fontSize = 38.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    text = callerName,
                    color = Color.White,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.SemiBold
                )
                if (phoneNumber.isNotBlank() && phoneNumber != callerName) {
                    Text(
                        text = phoneNumber,
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 15.sp
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = statusText,
                    color = Color(0xFFBAE6FD),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            AnimatedVisibility(visible = showKeypad && callState != SimpleCallState.RINGING) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    listOf(
                        listOf("1", "2", "3"),
                        listOf("4", "5", "6"),
                        listOf("7", "8", "9"),
                        listOf("*", "0", "#")
                    ).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                            row.forEach { d ->
                                LiquidGlassDialButton(
                                    digit = d,
                                    letters = "",
                                    size = 64.dp,
                                    onClick = { CallManager.playDtmf(d[0]) }
                                )
                            }
                        }
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 18.dp)
            ) {
                if (callState == SimpleCallState.RINGING) {
                    SlideToAnswerGlassPill(
                        onAnswered = { CallManager.answer() }
                    )
                    Spacer(Modifier.height(22.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(72.dp)
                            .liquidGlass(
                                shape = CircleShape,
                                tint = Color(0xFFEF4444),
                                fillAlpha = 0.78f,
                                borderAlpha = 0.85f
                            )
                            .clickable { CallManager.rejectOrHangup() }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CallEnd,
                            contentDescription = "Decline",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        CallControlGlassButton(
                            icon = Icons.Rounded.MicOff,
                            label = "Mute",
                            active = isMuted,
                            onClick = { CallManager.toggleMute() }
                        )
                        CallControlGlassButton(
                            icon = Icons.Rounded.Dialpad,
                            label = "Keypad",
                            active = showKeypad,
                            onClick = { showKeypad = !showKeypad }
                        )
                        CallControlGlassButton(
                            icon = Icons.Rounded.VolumeUp,
                            label = "Speaker",
                            active = isSpeakerOn,
                            onClick = { CallManager.toggleSpeaker() }
                        )
                        CallControlGlassButton(
                            icon = Icons.Rounded.Pause,
                            label = "Hold",
                            active = isOnHold,
                            onClick = { CallManager.toggleHold() }
                        )
                    }

                    Spacer(Modifier.height(30.dp))

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(76.dp)
                            .liquidGlass(
                                shape = CircleShape,
                                tint = Color(0xFFEF4444),
                                fillAlpha = 0.80f,
                                borderAlpha = 0.90f
                            )
                            .clickable { CallManager.rejectOrHangup() }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CallEnd,
                            contentDescription = "End Call",
                            tint = Color.White,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CallControlGlassButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(64.dp)
                .liquidGlass(
                    shape = CircleShape,
                    tint = Color.White,
                    fillAlpha = if (active) 0.85f else 0.16f,
                    borderAlpha = if (active) 0.95f else 0.45f
                )
                .clickable(onClick = onClick)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) Color(0xFF0F172A) else Color.White,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.85f),
            fontSize = 12.sp
        )
    }
}
