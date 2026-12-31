package com.liquidglass.dialer.telecom

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.TelecomManager
import android.telecom.VideoProfile
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.liquidglass.dialer.data.PhoneRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class SimpleCallState {
    IDLE, RINGING, DIALING, CONNECTING, ACTIVE, HOLDING, DISCONNECTED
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
            if (state != Call.STATE_RINGING) {
                inCallService?.stopIncomingAlerts()
            }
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
        inCallService?.stopIncomingAlerts()
        currentCall?.answer(VideoProfile.STATE_AUDIO_ONLY)
    }

    fun rejectOrHangup() {
        inCallService?.stopIncomingAlerts()
        val call = currentCall ?: return
        if (call.details.state == Call.STATE_RINGING) {
            call.reject(false, null)
        } else {
            call.disconnect()
        }
    }

    fun rejectWithSms(context: Context, message: String) {
        val number = _uiState.value.phoneNumber
        rejectOrHangup()
        openSms(context, number, message)
    }

    fun openSms(context: Context, number: String, body: String = "") {
        if (number.isBlank()) return
        try {
            val smsIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(number)}")).apply {
                if (body.isNotEmpty()) putExtra("sms_body", body)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(smsIntent)
        } catch (_: Exception) {
        }
    }

    fun openAddContact(context: Context, number: String) {
        if (number.isBlank()) return
        try {
            val intent = Intent(ContactsContract.Intents.Insert.ACTION).apply {
                type = ContactsContract.RawContacts.CONTENT_TYPE
                putExtra(ContactsContract.Intents.Insert.PHONE, number)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    fun shareContact(context: Context, name: String, number: String) {
        try {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, "$name: $number")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(send, "Share Contact").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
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
        if (_uiState.value.isOnHold) call.unhold() else call.hold()
    }

    fun playDtmf(digit: Char) {
        val call = currentCall ?: return
        call.playDtmfTone(digit)
        call.stopDtmfTone()
    }

    fun placeCall(context: Context, rawNumber: String, onNeedPermission: () -> Unit = {}) {
        val number = rawNumber.trim()
        if (number.isEmpty()) return

        val hasCallPermission = ContextCompat.checkSelfPermission(
            context, Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasCallPermission) {
            Toast.makeText(context, "Phone permission required to dial", Toast.LENGTH_SHORT).show()
            onNeedPermission()
            return
        }

        val encodedUri = Uri.parse("tel:${Uri.encode(number)}")
        try {
            val intent = Intent(Intent.ACTION_CALL, encodedUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            try {
                val tm = context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
                tm.placeCall(Uri.fromParts("tel", number, null), Bundle())
            } catch (e: Exception) {
                Toast.makeText(context, "Call failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
