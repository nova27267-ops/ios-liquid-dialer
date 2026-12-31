package com.liquidglass.dialer

import android.content.Context
import android.os.Bundle
import android.os.PowerManager
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Message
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liquidglass.dialer.data.DialerPrefs
import com.liquidglass.dialer.data.ThemeMode
import com.liquidglass.dialer.telecom.CallManager
import com.liquidglass.dialer.telecom.SimpleCallState
import com.liquidglass.dialer.ui.AppleKeypadButton
import com.liquidglass.dialer.ui.ApplePalette
import com.liquidglass.dialer.ui.CallPosterBackdrop
import com.liquidglass.dialer.ui.SlideToAnswerLiquidPill
import com.liquidglass.dialer.ui.iosLiquidGlass
import com.liquidglass.dialer.ui.iosTintedGlassButton
import com.liquidglass.dialer.ui.rememberApplePalette
import kotlinx.coroutines.delay
import java.util.Locale

class CallActivity : ComponentActivity() {

    private var proximityWakeLock: PowerManager.WakeLock? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        DialerPrefs.load(this)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        acquireProximityLock()

        setContent {
            val state by CallManager.uiState.collectAsState()
            val settings by DialerPrefs.state.collectAsState()
            val palette = rememberApplePalette(ThemeMode.NIGHT, settings.glassStyle)

            LaunchedEffect(state.state) {
                if (state.state == SimpleCallState.DISCONNECTED || state.state == SimpleCallState.IDLE) {
                    delay(650)
                    finish()
                }
            }

            AppleCallScreen(
                palette = palette,
                slideToAnswer = settings.slideToAnswer,
                hapticEnabled = settings.hapticFeedback,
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

    override fun onDestroy() {
        releaseProximityLock()
        super.onDestroy()
    }

    private fun acquireProximityLock() {
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            if (pm.isWakeLockLevelSupported(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK)) {
                proximityWakeLock = pm.newWakeLock(
                    PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK,
                    "LiquidGlassDialer:Proximity"
                )
                proximityWakeLock?.acquire(60 * 60 * 1000L)
            }
        } catch (_: Exception) {
        }
    }

    private fun releaseProximityLock() {
        try {
            if (proximityWakeLock?.isHeld == true) {
                proximityWakeLock?.release()
            }
        } catch (_: Exception) {
        }
        proximityWakeLock = null
    }
}

@Composable
private fun AppleCallScreen(
    palette: ApplePalette,
    slideToAnswer: Boolean,
    hapticEnabled: Boolean,
    callerName: String,
    phoneNumber: String,
    callState: SimpleCallState,
    connectTimeMillis: Long,
    isMuted: Boolean,
    isSpeakerOn: Boolean,
    isOnHold: Boolean
) {
    val context = LocalContext.current
    var elapsedSec by remember { mutableLongStateOf(0L) }
    var showKeypad by remember { mutableStateOf(false) }
    var showQuickReplies by remember { mutableStateOf(false) }

    val pulse by rememberInfiniteTransition(label = "callPulse").animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "pulse"
    )

    LaunchedEffect(callState, connectTimeMillis) {
        while (callState == SimpleCallState.ACTIVE) {
            val start = if (connectTimeMillis > 0L) connectTimeMillis else System.currentTimeMillis()
            elapsedSec = ((System.currentTimeMillis() - start) / 1000L).coerceAtLeast(0L)
            delay(1000)
        }
    }

    val statusText = when (callState) {
        SimpleCallState.RINGING -> "mobile"
        SimpleCallState.DIALING -> "calling..."
        SimpleCallState.CONNECTING -> "connecting..."
        SimpleCallState.HOLDING -> "on hold"
        SimpleCallState.DISCONNECTED -> "call ended"
        SimpleCallState.ACTIVE -> String.format(Locale.US, "%02d:%02d", elapsedSec / 60, elapsedSec % 60)
        SimpleCallState.IDLE -> ""
    }

    Box(modifier = Modifier.fillMaxSize()) {
        CallPosterBackdrop()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 28.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 26.dp)
            ) {
                Text(
                    text = statusText,
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = callerName,
                    color = Color.White,
                    fontSize = 35.sp,
                    fontWeight = FontWeight.Bold
                )
                if (phoneNumber.isNotBlank() && phoneNumber != callerName) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = phoneNumber,
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 15.sp
                    )
                }
                Spacer(Modifier.height(20.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(94.dp)
                        .scale(if (callState == SimpleCallState.RINGING) pulse else 1f)
                        .iosLiquidGlass(palette = palette, shape = CircleShape)
                ) {
                    Text(
                        text = callerName.firstOrNull()?.uppercase() ?: "#",
                        color = Color.White,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            AnimatedVisibility(visible = showQuickReplies && callState == SimpleCallState.RINGING) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf(
                        "Sorry, I can't talk right now.",
                        "I'm on my way.",
                        "Can I call you later?"
                    ).forEach { msg ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .iosLiquidGlass(palette = palette, shape = RoundedCornerShape(20.dp))
                                .clickable { CallManager.rejectWithSms(context, msg) }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Text(msg, color = Color.White, fontSize = 14.sp)
                        }
                    }
                }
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
                                AppleKeypadButton(
                                    digit = d,
                                    letters = "",
                                    palette = palette,
                                    hapticEnabled = hapticEnabled,
                                    size = 62.dp,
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
                    .padding(bottom = 16.dp)
            ) {
                if (callState == SimpleCallState.RINGING) {
                    CallGlassAction(Icons.Rounded.Message, "Message", showQuickReplies, palette) {
                        showQuickReplies = !showQuickReplies
                    }
                    Spacer(Modifier.height(16.dp))

                    if (slideToAnswer) {
                        SlideToAnswerLiquidPill(palette = palette, onAnswered = { CallManager.answer() })
                        Spacer(Modifier.height(20.dp))
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(74.dp)
                                .iosTintedGlassButton(palette.iosRed, CircleShape)
                                .clickable { CallManager.rejectOrHangup() }
                        ) {
                            Icon(Icons.Rounded.CallEnd, "Decline", tint = Color.White, modifier = Modifier.size(32.dp))
                        }
                    } else {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(74.dp)
                                    .iosTintedGlassButton(palette.iosRed, CircleShape)
                                    .clickable { CallManager.rejectOrHangup() }
                            ) {
                                Icon(Icons.Rounded.CallEnd, "Decline", tint = Color.White, modifier = Modifier.size(32.dp))
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(74.dp)
                                    .iosTintedGlassButton(palette.iosGreen, CircleShape)
                                    .clickable { CallManager.answer() }
                            ) {
                                Icon(Icons.Rounded.Call, "Answer", tint = Color.White, modifier = Modifier.size(32.dp))
                            }
                        }
                    }
                } else {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        CallGlassAction(Icons.Rounded.MicOff, "Mute", isMuted, palette) { CallManager.toggleMute() }
                        CallGlassAction(Icons.Rounded.Dialpad, "Keypad", showKeypad, palette) { showKeypad = !showKeypad }
                        CallGlassAction(Icons.Rounded.VolumeUp, "Speaker", isSpeakerOn, palette) { CallManager.toggleSpeaker() }
                        CallGlassAction(Icons.Rounded.Pause, "Hold", isOnHold, palette) { CallManager.toggleHold() }
                    }

                    Spacer(Modifier.height(26.dp))

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(74.dp)
                            .iosTintedGlassButton(palette.iosRed, CircleShape)
                            .clickable { CallManager.rejectOrHangup() }
                    ) {
                        Icon(Icons.Rounded.CallEnd, "End Call", tint = Color.White, modifier = Modifier.size(34.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun CallGlassAction(
    icon: ImageVector,
    label: String,
    active: Boolean,
    palette: ApplePalette,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(64.dp)
                .then(
                    if (active) Modifier.iosTintedGlassButton(Color.White, CircleShape)
                    else Modifier.iosLiquidGlass(palette = palette, shape = CircleShape)
                )
                .clickable(onClick = onClick)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) Color.Black else Color.White,
                modifier = Modifier.size(25.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(label, color = Color.White.copy(alpha = 0.88f), fontSize = 12.sp)
    }
}
