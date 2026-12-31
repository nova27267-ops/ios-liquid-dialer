package com.liquidglass.dialer

import android.Manifest
import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.liquidglass.dialer.data.DialerPrefs
import com.liquidglass.dialer.ui.DialerApp

class MainActivity : ComponentActivity() {

    private var isDefaultDialer by mutableStateOf(false)
    private var hasPermissions by mutableStateOf(false)
    private var initialNumber by mutableStateOf("")

    private val requiredPermissions = arrayOf(
        Manifest.permission.CALL_PHONE,
        Manifest.permission.READ_CONTACTS,
        Manifest.permission.READ_CALL_LOG,
        Manifest.permission.READ_PHONE_STATE,
        Manifest.permission.ANSWER_PHONE_CALLS
    )

    private val roleLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        refreshState()
        if (!hasPermissions) requestRuntimePermissions()
    }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        refreshState()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        DialerPrefs.load(this)
        extractNumber(intent)
        refreshState()

        setContent {
            DialerApp(
                initialNumber = initialNumber,
                isDefaultDialer = isDefaultDialer,
                hasPermissions = hasPermissions,
                onRequestDefaultDialer = { requestDefaultDialerRole() },
                onRequestPermissions = { requestRuntimePermissions() }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        extractNumber(intent)
    }

    override fun onResume() {
        super.onResume()
        refreshState()
    }

    private fun extractNumber(intent: Intent?) {
        val data = intent?.data
        if (data?.scheme == "tel") {
            initialNumber = data.schemeSpecificPart.orEmpty()
        }
    }

    private fun refreshState() {
        val roleManager = getSystemService(RoleManager::class.java)
        isDefaultDialer = roleManager?.isRoleHeld(RoleManager.ROLE_DIALER) == true
        hasPermissions = requiredPermissions.all {
            ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
        }
    }

    private fun requestDefaultDialerRole() {
        val roleManager = getSystemService(RoleManager::class.java) ?: return
        if (roleManager.isRoleAvailable(RoleManager.ROLE_DIALER) &&
            !roleManager.isRoleHeld(RoleManager.ROLE_DIALER)
        ) {
            roleLauncher.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_DIALER))
        }
    }

    private fun requestRuntimePermissions() {
        permissionLauncher.launch(requiredPermissions)
    }
}
