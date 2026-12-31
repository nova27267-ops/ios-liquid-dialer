package com.liquidglass.dialer.telecom

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraManager
import android.speech.tts.TextToSpeech
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import androidx.core.app.NotificationCompat
import com.liquidglass.dialer.CallActivity
import com.liquidglass.dialer.R
import com.liquidglass.dialer.data.DialerPrefs
import com.liquidglass.dialer.data.PhoneRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

class LiquidInCallService : InCallService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var flashJob: Job? = null
    private var tts: TextToSpeech? = null

    companion object {
        private const val CHANNEL_ID = "liquid_glass_incoming_calls"
        private const val NOTIF_ID = 2627
    }

    override fun onCreate() {
        super.onCreate()
        DialerPrefs.load(this)
        CallManager.attachService(this)
        ensureCallChannel()
    }

    override fun onDestroy() {
        stopIncomingAlerts()
        clearCallNotification()
        tts?.stop()
        tts?.shutdown()
        tts = null
        serviceScope.cancel()
        CallManager.attachService(null)
        super.onDestroy()
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        DialerPrefs.load(this)
        CallManager.onCallAdded(this, call)

        val number = call.details?.handle?.schemeSpecificPart.orEmpty()
        val callerName = PhoneRepository.resolveCallerName(this, number)
        val settings = DialerPrefs.state.value

        if (call.details.state == Call.STATE_RINGING) {
            if (settings.flashOnCall) startFlash()
            if (settings.announceCaller) announceCaller("Incoming call from $callerName")
        }

        // Launch CallActivity + post Full-Screen Intent notification (critical for Android 12 lock screen)
        val intent = Intent(this, CallActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        postFullScreenCallNotification(callerName, call.details.state == Call.STATE_RINGING, intent)
        try {
            startActivity(intent)
        } catch (_: Exception) {
        }
    }

    override fun onCallRemoved(call: Call) {
        stopIncomingAlerts()
        clearCallNotification()
        super.onCallRemoved(call)
        CallManager.onCallRemoved(call)
    }

    @Suppress("DEPRECATION")
    override fun onCallAudioStateChanged(audioState: CallAudioState?) {
        super.onCallAudioStateChanged(audioState)
        CallManager.onAudioStateChanged(audioState)
    }

    fun stopIncomingAlerts() {
        flashJob?.cancel()
        flashJob = null
        try {
            val cm = getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val camId = cm.cameraIdList.firstOrNull() ?: return
            cm.setTorchMode(camId, false)
        } catch (_: Exception) {
        }
    }

    private fun ensureCallChannel() {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Incoming & Active Calls",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Full-screen Liquid Glass call screen alerts"
            setSound(null, null)
            enableVibration(false)
        }
        nm.createNotificationChannel(channel)
    }

    private fun postFullScreenCallNotification(caller: String, isRinging: Boolean, intent: Intent) {
        try {
            val pi = PendingIntent.getActivity(
                this, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notif = NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(caller)
                .setContentText(if (isRinging) "Incoming call" else "Ongoing call")
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_CALL)
                .setOngoing(true)
                .setFullScreenIntent(pi, true)
                .setContentIntent(pi)
                .build()
            val nm = getSystemService(NotificationManager::class.java)
            nm?.notify(NOTIF_ID, notif)
        } catch (_: Exception) {
        }
    }

    private fun clearCallNotification() {
        try {
            getSystemService(NotificationManager::class.java)?.cancel(NOTIF_ID)
        } catch (_: Exception) {
        }
    }

    private fun startFlash() {
        stopIncomingAlerts()
        flashJob = serviceScope.launch(Dispatchers.IO) {
            try {
                val cm = getSystemService(Context.CAMERA_SERVICE) as CameraManager
                val camId = cm.cameraIdList.firstOrNull() ?: return@launch
                repeat(20) {
                    cm.setTorchMode(camId, true)
                    delay(200)
                    cm.setTorchMode(camId, false)
                    delay(280)
                }
            } catch (_: Exception) {
            }
        }
    }

    private fun announceCaller(text: String) {
        try {
            tts?.shutdown()
            tts = TextToSpeech(this) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    tts?.language = Locale.getDefault()
                    tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "caller_id")
                }
            }
        } catch (_: Exception) {
        }
    }
}
