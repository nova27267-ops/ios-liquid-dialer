package com.liquidglass.dialer.telecom

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.TelecomManager
import android.telecom.VideoProfile
import androidx.core.content.ContextCompat
import com.liquidglass.dialer.data.PhoneRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class SimpleCallState {
    IDLE,
    RINGING,
    DIALING,
    CONNECTING,
    ACTIVE,
    HOLDING,
    DISCONNECTED
}

data class CallUiState(
    val phoneNumber: String = "",
    val callerName: String = "",
    val state: SimpleCallState = SimpleCallState.IDLE,
    val connectTimeMillis: Long = 0L,
    val isMuted: Boolean = false,
    val isSpeakerOn: Boolean = false,
    val isOnHold: Boolean = false
)

object CallManager {

    private val _uiState = MutableStateFlow(CallUiState())
    val uiState: StateFlow<CallUiState> = _uiState.asStateFlow()

    private var currentCall: Call? = null
    private var inCallService: LiquidInCallService? = null

    private val callCallback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            updateFromCall(call, state)
        }
    }

    fun attachService(service: LiquidInCallService?) {
        inCallService = service
    }

    fun onCallAdded(context: Context, call: Call) {
        currentCall?.unregisterCallback(callCallback)
        currentCall = call
        call.registerCallback(callCallback)

        val number = call.details?.handle?.schemeSpecificPart.orEmpty()
        val displayName = PhoneRepository.resolveCallerName(context, number)
        _uiState.value = CallUiState(
            phoneNumber = number,
            callerName = displayName,
            state = mapState(call.details.state),
            connectTimeMillis = call.details.connectTimeMillis
        )
    }

    fun onCallRemoved(call: Call) {
        if (currentCall == call) {
            call.unregisterCallback(callCallback)
            currentCall = null
            _uiState.update { it.copy(state = SimpleCallState.DISCONNECTED) }
        }
    }

    @Suppress("DEPRECATION")
    fun onAudioStateChanged(audioState: CallAudioState?) {
        if (audioState == null) return
        _uiState.update {
            it.copy(
                isMuted = audioState.isMuted,
                isSpeakerOn = audioState.route == CallAudioState.ROUTE_SPEAKER
            )
        }
    }

    private fun updateFromCall(call: Call, state: Int) {
        val mapped = mapState(state)
        _uiState.update {
            it.copy(
                state = mapped,
                connectTimeMillis = if (mapped == SimpleCallState.ACTIVE && it.connectTimeMillis == 0L) {
                    call.details.connectTimeMillis.takeIf { t -> t > 0L } ?: System.currentTimeMillis()
                } else {
                    it.connectTimeMillis
                },
                isOnHold = mapped == SimpleCallState.HOLDING
            )
        }
    }

    private fun mapState(state: Int): SimpleCallState = when (state) {
        Call.STATE_RINGING -> SimpleCallState.RINGING
        Call.STATE_DIALING -> SimpleCallState.DIALING
        Call.STATE_CONNECTING -> SimpleCallState.CONNECTING
        Call.STATE_ACTIVE -> SimpleCallState.ACTIVE
        Call.STATE_HOLDING -> SimpleCallState.HOLDING
        Call.STATE_DISCONNECTED, Call.STATE_DISCONNECTING -> SimpleCallState.DISCONNECTED
        else -> SimpleCallState.CONNECTING
    }

    fun answer() {
        currentCall?.answer(VideoProfile.STATE_AUDIO_ONLY)
    }

    fun rejectOrHangup() {
        val call = currentCall ?: return
        if (call.details.state == Call.STATE_RINGING) {
            call.reject(false, null)
        } else {
            call.disconnect()
        }
    }

    fun toggleMute() {
        val next = !_uiState.value.isMuted
        inCallService?.setMuted(next)
        _uiState.update { it.copy(isMuted = next) }
    }

    @Suppress("DEPRECATION")
    fun toggleSpeaker() {
        val next = !_uiState.value.isSpeakerOn
        inCallService?.setAudioRoute(
            if (next) CallAudioState.ROUTE_SPEAKER else CallAudioState.ROUTE_EARPIECE
        )
        _uiState.update { it.copy(isSpeakerOn = next) }
    }

    fun toggleHold() {
        val call = currentCall ?: return
        if (_uiState.value.isOnHold) {
            call.unhold()
        } else {
            call.hold()
        }
    }

    fun playDtmf(digit: Char) {
        val call = currentCall ?: return
        call.playDtmfTone(digit)
        call.stopDtmfTone()
    }

    fun placeCall(context: Context, rawNumber: String) {
        val number = rawNumber.trim()
        if (number.isEmpty()) return
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val telecomManager = context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
        val uri = Uri.fromParts("tel", number, null)
        telecomManager.placeCall(uri, Bundle())
    }
}
